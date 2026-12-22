LOCAL_PATH := $(call my-dir)
include $(CLEAR_VARS)
LOCAL_MODULE := host
LOCAL_SRC_FILES := host.cpp screen.cpp
LOCAL_C_INCLUDES := $(LOCAL_PATH)/../../../../../libretro-common/include
LOCAL_CPPFLAGS := -std=c++17 -Wall -O2
LOCAL_LDLIBS := -llog -landroid -laaudio -ldl -lEGL -lGLESv3
include $(BUILD_SHARED_LIBRARY)
