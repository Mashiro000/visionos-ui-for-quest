# Quest 中文拼音与离线听写调研

首选组合是 **librime + 朙月拼音**和 **sherpa-onnx + 普通话小型 Zipformer**。在现有 `QuestInputMethodService` 里接入拼音候选和语音结果，沿用 Compose 键盘、候选区和 Android 编辑器连接。多语言需求明确后，用同一组录音比较中英 Zipformer、SenseVoice 和 Whisper。以下为源码和模型文档调研，Quest 上的性能和兼容性待实测。

## 中文输入

| 方案 | 与现有项目的关系 |
| --- | --- |
| **librime + 朙月拼音** | librime 是 BSD-3-Clause 的 C/C++ 核心，可用自写 JNI 接入。在每个输入会话处理按键、读预编辑与候选、选词并取出提交文本。朙月拼音是独立方案，仓库标注 LGPL-3.0。发包前按实际打包内容核对方案、词库、插件和依赖的许可证与声明。[librime](https://github.com/rime/librime) · [C API](https://github.com/rime/librime/blob/master/src/rime_api.h) · [朙月拼音](https://github.com/rime/rime-luna-pinyin) |
| **Trime 同文** | 完整 Android Rime 键盘，适合验证拼音交互与 Android 部署。项目使用 GPL-3.0，且列有单独许可的扩展，包括 GPL-3.0 的 librime-octagram。可以独立安装作对照，自写适配层直接调用 librime。[Trime](https://github.com/osfans/trime) |
| **Fcitx5 for Android** | 完整 Android 移植，仓库为 LGPL-2.1，内置全拼、双拼、五笔、仓颉与码表输入。适合做独立对照。如果需要自选词法后端，可研究上游 LibIME，再单独核对 Android 构建、词典及语言模型资产。[Fcitx5 for Android](https://github.com/fcitx5-android/fcitx5-android) · [LibIME](https://github.com/fcitx/libime) |

现有 `suggest` 按英文前缀替换文本并可能加空格。中文候选走独立选词路径，避免复用这条提交逻辑。拼音键、退格和候选选择更新 Rime 会话，预编辑用 `InputConnection.setComposingText`，引擎确认的汉字用 `commitText`。输入目标切换、光标移出预编辑区或键盘隐藏时，确保候选和编辑器中的组合态一致。区分界面语言与输入语言，密码字段关闭语音和候选，尊重禁止个性化学习标志。[InputConnection](https://developer.android.com/reference/android/view/inputmethod/InputConnection) · [EditorInfo](https://developer.android.com/reference/android/view/inputmethod/EditorInfo)

## 离线听写

现有 `KeyboardWindow` 在演示 Activity 中用 `RecognizerIntent` 启动系统识别。系统级 `QuestInputMethodService` 的听写接入需要单独验证应用外编辑器、麦克风权限和输入会话生命周期。

| 方案 | 适合的交互与已核实体积 |
| --- | --- |
| **sherpa-onnx + 普通话 Zipformer** | 原生流式，可在讲话时显示部分结果。2025-04-01 小型 CTC INT8 的 `model.int8.onnx` 约 **25 MiB**，原始权重模型卡标注 Apache-2.0。sherpa-onnx 运行库也是 Apache-2.0，并有 Android 集成示例。[模型文件](https://k2-fsa.github.io/sherpa/onnx/pretrained_models/online-ctc/zipformer-ctc-models.html#sherpa-onnx-streaming-zipformer-small-ctc-zh-int8-2025-04-01-chinese) · [模型卡](https://huggingface.co/csukuangfj/icefall-streaming-zipformer-small-ctc-zh-2025-04-01) · [Android 示例](https://k2-fsa.github.io/sherpa/onnx/android/build-sherpa-onnx.html) · [运行库许可](https://github.com/k2-fsa/sherpa-onnx/blob/master/LICENSE) |
| **sherpa-onnx + 小型中英 Zipformer** | 2023-02-16 双语流式模型。官方麦克风示例使用 INT8 encoder、FP32 decoder 和 INT8 joiner，三份 ONNX 合计约 **58 MiB**，另有 tokens。公开文档指向社区模型，分发权限待核对具体权重。[双语模型与示例](https://k2-fsa.github.io/sherpa/onnx/pretrained_models/online-transducer/zipformer-transducer-models.html#sherpa-onnx-streaming-zipformer-small-bilingual-zh-en-2023-02-16-bilingual-chinese-english) |
| **sherpa-onnx + SenseVoiceSmall** | 2024-07-17 INT8 ONNX 约 **228 MiB**，支持普通话、粤语、英语、日语、韩语，开启 ITN 可输出标点。用 VAD 切段再调用离线识别器，适合停顿或松开麦克风后提交。官方权重使用 FunASR 模型协议 v1.1，条款含署名和模型名要求。发布前核对选用的 ONNX 导出及适用条款。[模型和 Android 示例](https://k2-fsa.github.io/sherpa/onnx/sense-voice/pretrained.html) · [模型协议](https://github.com/modelscope/FunASR/blob/58830eca4012644aac0c3218c3ccc7d98f003fda/MODEL_LICENSE) |
| **whisper.cpp** | MIT 的 C/C++ 库，有 Android 示例。官方 Whisper 代码与权重同为 MIT。多语言 tiny 约 **75 MiB**，base 约 **142 MiB**，均为上游表中的未量化磁盘体积。选无 `.en` 后缀的模型。上游实时麦克风示例按窗口反复转录，可作识别质量和分段延迟对照。[whisper.cpp](https://github.com/ggml-org/whisper.cpp) · [Whisper 模型与许可](https://github.com/openai/whisper#available-models-and-languages) |
| **Android 系统识别 / FUTO Voice Input** | Android 端侧识别从 API 31 起可查询设备可用性，普通话能力和离线资源须在目标 Horizon OS 验证。FUTO 提供独立 Android 语音应用，可作为第三方语音入口对照，源码采用 FUTO Source First License 1.0。[Android SpeechRecognizer](https://developer.android.com/reference/android/speech/SpeechRecognizer) · [FUTO Voice Input](https://github.com/futo-org/voice-input) |
| **Sayboard / Vosk** | Sayboard 是 GPL-3.0 的完整 Android 端侧语音 IME，安装 Vosk 模型后可用于录音与文本提交的独立对照。Vosk 模型按具体文件分别授权。[Sayboard](https://github.com/ElishaAz/Sayboard) · [Vosk 模型列表](https://alphacephei.com/vosk/models) |

模型体积是发布文档中的磁盘文件近似值。整包大小、运行内存和推理速度另行测量。

## Quest 真机验证

1. **拼音**：对同一组全拼、候选翻页、退格、中英切换、符号、编辑光标移动、密码与跨应用输入用例验证候选及提交结果。用手柄和手势在现有键盘内操作，确认候选栏和预编辑文字的宽度、截断及点击区域。
2. **听写**：先在目标 Quest 检查 ABI 和 Android 识别器可用性，再用对应的 sherpa-onnx Android 示例和 IME 内原型分别验证麦克风。测试首次授权、拒绝、全局关闭麦克风、键盘隐藏、切换输入目标和断网。由用户主动启动，`AudioRecord` 需 `RECORD_AUDIO`。解码放工作线程，取消时释放录音并丢弃旧会话回调，确认文本只写入原编辑目标。[AudioRecord](https://developer.android.com/reference/android/media/AudioRecord) · [InputMethodService](https://developer.android.com/reference/android/inputmethodservice/InputMethodService)
3. **比较**：用同一组普通话、短句、中英混说和有背景噪声的录音，记录首个部分结果耗时、停说到最终结果耗时、中文字符错误率、包体、峰值 PSS 和连续使用时的输入卡顿。现场测试覆盖一次冷启动和持续使用，模型选择以 Quest 真机数据为准。
