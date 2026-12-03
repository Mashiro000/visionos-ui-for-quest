#include <cstring>
#include <jni.h>
#include <rime_api.h>

namespace {
RimeApi* api() { return rime_get_api(); }

jstring text(JNIEnv* env, const char* utf8) {
    if (!utf8) return nullptr;
    jclass stringClass = env->FindClass("java/lang/String");
    if (!stringClass) return nullptr;
    jmethodID ctor = env->GetMethodID(stringClass, "<init>", "([BLjava/lang/String;)V");
    const auto size = static_cast<jsize>(std::strlen(utf8));
    jbyteArray bytes = env->NewByteArray(size);
    if (!ctor || !bytes) return nullptr;
    env->SetByteArrayRegion(bytes, 0, size, reinterpret_cast<const jbyte*>(utf8));
    jstring charset = env->NewStringUTF("UTF-8");
    return charset ? static_cast<jstring>(env->NewObject(stringClass, ctor, bytes, charset)) : nullptr;
}
}

extern "C" JNIEXPORT jboolean JNICALL
Java_dev_questui_QuestRime_initialize(JNIEnv* env, jobject, jstring shared, jstring user) {
    const char* sharedDir = env->GetStringUTFChars(shared, nullptr);
    const char* userDir = env->GetStringUTFChars(user, nullptr);
    bool ready = false;
    if (sharedDir && userDir) {
        RIME_STRUCT(RimeTraits, traits);
        traits.shared_data_dir = sharedDir;
        traits.user_data_dir = userDir;
        traits.min_log_level = 3;
        traits.log_dir = "";
        traits.app_name = "rime.questui";
        traits.distribution_name = "Quest UI";
        traits.distribution_code_name = "questui";
        traits.distribution_version = "1";
        api()->setup(&traits);
        api()->initialize(&traits);
        if (api()->start_maintenance(false)) api()->join_maintenance_thread();
        auto session = api()->create_session();
        ready = session && api()->select_schema(session, "quest_pinyin") &&
            api()->process_key(session, 'n', 0);
        if (ready) {
            RimeCandidateListIterator probe{};
            ready = api()->candidate_list_begin(session, &probe);
            if (ready) {
                ready = api()->candidate_list_next(&probe);
                api()->candidate_list_end(&probe);
            }
        }
        if (session) api()->destroy_session(session);
        if (!ready) api()->finalize();
    }
    if (sharedDir) env->ReleaseStringUTFChars(shared, sharedDir);
    if (userDir) env->ReleaseStringUTFChars(user, userDir);
    return ready;
}

extern "C" JNIEXPORT jlong JNICALL
Java_dev_questui_QuestRime_create(JNIEnv* env, jobject, jstring schema) {
    const char* id = env->GetStringUTFChars(schema, nullptr);
    if (!id) return 0;
    auto session = api()->create_session();
    const bool ready = session && api()->select_schema(session, id);
    env->ReleaseStringUTFChars(schema, id);
    if (session && !ready) {
        api()->destroy_session(session);
        return 0;
    }
    return static_cast<jlong>(session);
}

extern "C" JNIEXPORT void JNICALL
Java_dev_questui_QuestRime_destroy(JNIEnv*, jobject, jlong session) {
    api()->destroy_session(static_cast<RimeSessionId>(session));
}

extern "C" JNIEXPORT jboolean JNICALL
Java_dev_questui_QuestRime_key(JNIEnv*, jobject, jlong session, jint key) {
    return api()->process_key(static_cast<RimeSessionId>(session), key, 0);
}

extern "C" JNIEXPORT jboolean JNICALL
Java_dev_questui_QuestRime_select(JNIEnv*, jobject, jlong session, jint index) {
    return index >= 0 && api()->select_candidate(static_cast<RimeSessionId>(session), index);
}

extern "C" JNIEXPORT jstring JNICALL
Java_dev_questui_QuestRime_commit(JNIEnv* env, jobject, jlong session) {
    RIME_STRUCT(RimeCommit, commit);
    if (!api()->get_commit(static_cast<RimeSessionId>(session), &commit)) return nullptr;
    auto result = text(env, commit.text);
    api()->free_commit(&commit);
    return result;
}

extern "C" JNIEXPORT jstring JNICALL
Java_dev_questui_QuestRime_input(JNIEnv* env, jobject, jlong session) {
    return text(env, api()->get_input(static_cast<RimeSessionId>(session)));
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_dev_questui_QuestRime_candidates(JNIEnv* env, jobject, jlong session, jint first, jint limit) {
    auto stringClass = env->FindClass("java/lang/String");
    if (!stringClass) return nullptr;
    auto result = env->NewObjectArray(limit, stringClass, nullptr);
    if (!result) return nullptr;
    RimeCandidateListIterator iterator{};
    if (first >= 0 && api()->candidate_list_from_index(static_cast<RimeSessionId>(session), &iterator, first)) {
        for (int i = 0; i < limit && api()->candidate_list_next(&iterator); ++i) {
            if (env->PushLocalFrame(8) != JNI_OK) break;
            env->SetObjectArrayElement(result, i, text(env, iterator.candidate.text));
            env->PopLocalFrame(nullptr);
            if (env->ExceptionCheck()) break;
        }
        api()->candidate_list_end(&iterator);
    }
    return result;
}
