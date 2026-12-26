LOCAL_PATH := $(call my-dir)

include $(CLEAR_VARS)
LOCAL_MODULE    := voidshield
LOCAL_SRC_FILES := voidshield.c
LOCAL_LDLIBS    := -llog
LOCAL_CFLAGS    := -O2 -fvisibility=hidden
include $(BUILD_SHARED_LIBRARY)
