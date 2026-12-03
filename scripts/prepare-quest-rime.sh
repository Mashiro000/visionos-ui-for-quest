#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
sdk="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Library/Android/sdk}}"
ndk="${ANDROID_NDK_HOME:-$sdk/ndk/28.2.13676358}"
case "$(uname -s)" in
    Darwin) host=darwin-x86_64 ;;
    Linux) host=linux-x86_64 ;;
    *) printf 'Unsupported Android NDK host\n' >&2; exit 1 ;;
esac
bin="$ndk/toolchains/llvm/prebuilt/$host/bin"
test -x "$bin/aarch64-linux-android26-clang++"
cache="${QUEST_RIME_CACHE:-$root/build/questRimeSources}"
build="$root/quest-ui/build/questRime"
prebuilt_revision=3f987c60ae1485a7b2a2cf7db301726af4700f29
dictionary_revision=927e1cf1d3eeb9bf4be85e3f684dba4dd485b6f6

fetch_revision() {
    local directory="$1" url="$2" revision="$3"
    if [[ ! -d "$directory/.git" ]]; then
        git init --quiet "$directory"
        git -C "$directory" remote add origin "$url"
        git -C "$directory" config remote.origin.promisor true
        git -C "$directory" config remote.origin.partialclonefilter blob:none
    fi
    if ! git -C "$directory" cat-file -e "$revision^{commit}" 2>/dev/null; then
        git -C "$directory" fetch --depth 1 --filter=blob:none origin "$revision"
    fi
}

mkdir -p "$cache" "$(dirname "$build")"
prebuilt="$cache/prebuilt"
dictionary="$cache/rime-ice"
fetch_revision "$prebuilt" https://github.com/fcitx5-android/prebuilt.git "$prebuilt_revision"
fetch_revision "$dictionary" https://github.com/iDvel/rime-ice.git "$dictionary_revision"
staging="$(mktemp -d "$(dirname "$build")/quest-rime.XXXXXX")"
trap 'rm -rf "$staging"' EXIT
mkdir -p "$staging/native" "$staging/output/jniLibs/arm64-v8a" "$staging/output/libs" "$staging/output/assets/quest_rime" "$staging/output/assets/quest_asr" "$staging/output/assets/quest_licenses"
native="$staging/native"
assets="$staging/output/assets/quest_rime"

for entry in librime/rime glog/glog leveldb/leveldb marisa/marisa opencc/opencc yaml-cpp/yaml-cpp; do
    git -C "$prebuilt" show "$prebuilt_revision:${entry%/*}/arm64-v8a/lib/lib${entry#*/}.a" > "$native/lib${entry#*/}.a"
done
for header in rime_api.h rime_api_deprecated.h rime_api_stdbool.h; do
    git -C "$prebuilt" show "$prebuilt_revision:librime/arm64-v8a/include/$header" > "$native/$header"
done

"$bin/aarch64-linux-android26-clang++" -shared -O2 -I"$native" \
    "$root/quest-ui/src/main/cpp/quest_rime.cpp" -Wl,--no-undefined \
    -Wl,--start-group "$native"/*.a -Wl,--end-group -static-libstdc++ -llog \
    -o "$staging/output/jniLibs/arm64-v8a/libquest_rime.so"
"$bin/llvm-strip" --strip-unneeded "$staging/output/jniLibs/arm64-v8a/libquest_rime.so"

for table in 8105 base ext others; do
    git -C "$dictionary" show "$dictionary_revision:cn_dicts/$table.dict.yaml" > "$assets/$table.dict.yaml"
done
cat > "$assets/quest_pinyin.dict.yaml" <<'DICT'
# Quest all-pinyin imports selected tables from Rime Ice.
---
name: quest_pinyin
version: '1'
sort: by_weight
import_tables: [8105, base, ext, others]
...
DICT
while read -r name revision; do
    archive="$cache/rime-$name-$revision.tar.gz"
    if [[ ! -s "$archive" ]]; then
        curl -fsSL "https://codeload.github.com/rime/rime-$name/tar.gz/$revision" -o "$archive.tmp"
        mv "$archive.tmp" "$archive"
    fi
    source="$staging/rime-$name"
    mkdir -p "$source"
    tar -xzf "$archive" --strip-components=1 -C "$source"
    find "$source" -maxdepth 1 -name '*.yaml' ! -name default.yaml -exec cp {} "$assets/" \;
    if [[ -f "$source/essay.txt" ]]; then cp "$source/essay.txt" "$assets/"; fi
    if [[ -f "$source/LICENSE" ]]; then
        notice="$staging/output/assets/quest_licenses/20-Rime $name.txt"
        {
            printf 'https://github.com/rime/rime-%s/tree/%s\n\n' "$name" "$revision"
            if [[ -f "$source/AUTHORS" ]]; then cat "$source/AUTHORS"; printf '\n'; fi
            cat "$source/LICENSE"
        } > "$notice"
    fi
done <<'RIME_SCHEMES'
prelude 082425ea0684bca36474415d4a0e8db9b016487e
essay d95eeae056df429ecf993038c325a216f0b28c5b
bopomofo 6085c9a38a4a728047862b33d67eee18aa86f3b9
terra-pinyin 723e51bc266cf9464530c1ddedb856aa18e3da34
luna-pinyin 84685a7e7793e43278ca29368977b79d74d37a03
cangjie fcb3d7dd94ac1304663d575727d24d8107f6b082
quick 207d1efcc0dc9574510b61be861544edcf993736
stroke 1e8fff9b9494ddec23b0cbc526bcfd8171a6fd48
double-pinyin 01a13287cbd27819be1c34fa1ddc1b3643d5001b
wubi 152a0d3f3efe40cae216d1e3b338242446848d07
pinyin-simp 0c6861ef7420ee780270ca6d993d18d4101049d0
RIME_SCHEMES

awk '
    /^schema_list:/ {
        print "schema_list:"
        print "  - schema: quest_pinyin"
        print "  - schema: bopomofo"
        print "  - schema: luna_pinyin"
        print "  - schema: terra_pinyin_12345"
        print "  - schema: cangjie5"
        print "  - schema: quick5"
        print "  - schema: stroke"
        print "  - schema: double_pinyin"
        print "  - schema: double_pinyin_flypy"
        print "  - schema: double_pinyin_abc"
        print "  - schema: double_pinyin_mspy"
        print "  - schema: double_pinyin_pyjj"
        print "  - schema: double_pinyin_st"
        print "  - schema: wubi86"
        replacing = 1
        next
    }
    replacing && /^  - schema:/ { next }
    { replacing = 0; print }
' "$staging/rime-prelude/default.yaml" > "$assets/default.yaml"

mkdir -p "$assets/opencc"
git -C "$prebuilt" ls-tree --name-only "$prebuilt_revision:opencc/data" | while IFS= read -r file; do
    git -C "$prebuilt" show "$prebuilt_revision:opencc/data/$file" > "$assets/opencc/$file"
done

{ printf '%s\n' "$dictionary_revision"; cat "$0"; cat "$root/quest-ui/src/main/assets/quest_rime/quest_pinyin.schema.yaml"; } |
    openssl dgst -sha1 | awk '{ print $NF }' > "$assets/version.txt"

sherpa_version=2.0.3
sherpa_aar="$cache/sherpa-onnx-static-link-onnxruntime-$sherpa_version.aar"
if [[ ! -s "$sherpa_aar" ]]; then
    curl -fsSL "https://github.com/k2-fsa/sherpa-onnx/releases/download/v$sherpa_version/sherpa-onnx-static-link-onnxruntime-$sherpa_version.aar" -o "$sherpa_aar.tmp"
    mv "$sherpa_aar.tmp" "$sherpa_aar"
fi
unzip -p "$sherpa_aar" jni/arm64-v8a/libsherpa-onnx-jni.so > "$staging/output/jniLibs/arm64-v8a/libsherpa-onnx-jni.so"
unzip -p "$sherpa_aar" classes.jar > "$staging/output/libs/sherpa-onnx.jar"

asr_model_name=sherpa-onnx-streaming-zipformer-small-ctc-zh-int8-2025-04-01
asr_archive="$cache/$asr_model_name.tar.bz2"
if [[ ! -s "$asr_archive" ]]; then
    curl -fsSL "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/$asr_model_name.tar.bz2" -o "$asr_archive.tmp"
    mv "$asr_archive.tmp" "$asr_archive"
fi
asr_stage="$staging/asr"
mkdir -p "$asr_stage"
tar -xjf "$asr_archive" -C "$asr_stage"
cp "$asr_stage/$asr_model_name/model.int8.onnx" "$staging/output/assets/quest_asr/model.int8.onnx"
cp "$asr_stage/$asr_model_name/tokens.txt" "$staging/output/assets/quest_asr/tokens.txt"
printf '%s\n' "$asr_model_name" > "$staging/output/assets/quest_asr/version.txt"

cat > "$staging/output/assets/quest_licenses/30-sherpa-onnx.txt" <<'SHERPA_LICENSE'
https://github.com/k2-fsa/sherpa-onnx (v2.0.3)
https://huggingface.co/csukuangfj/icefall-streaming-zipformer-small-ctc-zh-2025-04-01

Apache License, Version 2.0
http://www.apache.org/licenses/LICENSE-2.0
SHERPA_LICENSE

mkdir -p "$build"
rm -rf "$build/assets" "$build/jniLibs" "$build/libs"
mv "$staging/output/assets" "$staging/output/jniLibs" "$staging/output/libs" "$build/"
printf 'Generated Quest Rime + Sherpa-ONNX ASR resources in %s\n' "$build"
