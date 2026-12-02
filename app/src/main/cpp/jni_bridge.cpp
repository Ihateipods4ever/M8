#include <jni.h>

extern "C" {
long blk_size(const char *);
int  blk_write_verify(const char *, long, int);
}

static jlong n_blksz(JNIEnv *e, jobject, jstring d) {
    const char *s = e->GetStringUTFChars(d, nullptr);
    jlong r = blk_size(s);
    e->ReleaseStringUTFChars(d, s);
    return r;
}

static jint n_blkwrite(JNIEnv *e, jobject, jstring d, jlong off, jint v) {
    const char *s = e->GetStringUTFChars(d, nullptr);
    jint r = blk_write_verify(s, (long)off, v);
    e->ReleaseStringUTFChars(d, s);
    return r;
}

static const JNINativeMethod gMethods[] = {
    { "nativeBlkSize",  "(Ljava/lang/String;)J",   (void *)n_blksz },
    { "nativeBlkWrite", "(Ljava/lang/String;JI)I", (void *)n_blkwrite }
};

JNIEXPORT jint JNI_OnLoad(JavaVM *vm, void *) {
    JNIEnv *env = nullptr;
    if (vm->GetEnv(reinterpret_cast<void **>(&env), JNI_VERSION_1_6) != JNI_OK) {
        return JNI_ERR;
    }
    jclass cls = env->FindClass("ai/venice/m8sunshine/Native");
    if (!cls) return JNI_ERR;
    if (env->RegisterNatives(cls, gMethods, sizeof(gMethods) / sizeof(gMethods[0])) < 0) {
        return JNI_ERR;
    }
    return JNI_VERSION_1_6;
}
