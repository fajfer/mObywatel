# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2
cmake_minimum_required(VERSION 3.22)
project(obywatel_llama LANGUAGES C CXX)

if(ANDROID AND NOT ANDROID_ABI MATCHES "^(arm64-v8a|x86_64)$")
    message(FATAL_ERROR "Local inference supports arm64-v8a and x86_64 only")
endif()

set(CMAKE_POSITION_INDEPENDENT_CODE ON)
set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)
set(GGML_NATIVE OFF CACHE BOOL "" FORCE)
set(GGML_CCACHE OFF CACHE BOOL "" FORCE)
option(OBYWATEL_ENABLE_CCACHE "Use ccache as C and C++ compiler launcher" OFF)
if(OBYWATEL_ENABLE_CCACHE)
    find_program(OBYWATEL_CCACHE_EXECUTABLE NAMES ccache REQUIRED)
    set(CMAKE_C_COMPILER_LAUNCHER "${OBYWATEL_CCACHE_EXECUTABLE}")
    set(CMAKE_CXX_COMPILER_LAUNCHER "${OBYWATEL_CCACHE_EXECUTABLE}")
endif()
set(GGML_CPU ON CACHE BOOL "" FORCE)
set(GGML_CPU_ALL_VARIANTS OFF CACHE BOOL "" FORCE)
set(GGML_CPU_KLEIDIAI OFF CACHE BOOL "" FORCE)
set(GGML_BACKEND_DL OFF CACHE BOOL "" FORCE)
set(GGML_OPENMP OFF CACHE BOOL "" FORCE)
set(GGML_LLAMAFILE OFF CACHE BOOL "" FORCE)
set(GGML_BLAS OFF CACHE BOOL "" FORCE)
set(GGML_METAL OFF CACHE BOOL "" FORCE)
set(GGML_CUDA OFF CACHE BOOL "" FORCE)
set(GGML_VULKAN OFF CACHE BOOL "" FORCE)
set(GGML_OPENCL OFF CACHE BOOL "" FORCE)
set(GGML_RPC OFF CACHE BOOL "" FORCE)
# A portable CPU baseline also applies to host tests. No global -march flag.
foreach(feature SSE42 AVX AVX2 AVX_VNNI BMI2 FMA F16C AVX512 AVX512_VBMI AVX512_VNNI AVX512_BF16 AMX_TILE AMX_INT8 AMX_BF16)
    set(GGML_${feature} OFF CACHE BOOL "" FORCE)
endforeach()
foreach(component COMMON EXAMPLES TESTS TOOLS SERVER APP UI MTMD)
    set(LLAMA_BUILD_${component} OFF CACHE BOOL "" FORCE)
endforeach()
set(LLAMA_OPENSSL OFF CACHE BOOL "" FORCE)
set(LLAMA_SUBPROCESS OFF CACHE BOOL "" FORCE)
set(LLAMA_LLGUIDANCE OFF CACHE BOOL "" FORCE)
set(LLAMA_CONNECT OFF CACHE BOOL "" FORCE)
set(LLAMA_USE_PREBUILT_UI OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_IS_DEV OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_COMMIT "1579b02545274244eb159d204218d8dfab37baf0" CACHE STRING "" FORCE)
set(GGML_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(GGML_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)

include(FetchContent)
FetchContent_Declare(llama
    URL https://github.com/ggml-org/llama.cpp/archive/1579b02545274244eb159d204218d8dfab37baf0.tar.gz
        https://codeload.github.com/ggml-org/llama.cpp/tar.gz/1579b02545274244eb159d204218d8dfab37baf0
    TLS_VERIFY TRUE
    TIMEOUT 120
    INACTIVITY_TIMEOUT 30
    URL_HASH SHA256=4dbb399c78926173db017bf6305c2293193d6701def327ecb886790ec8016862
    DOWNLOAD_EXTRACT_TIMESTAMP TRUE)
FetchContent_MakeAvailable(llama)

add_library(obywatel_llama SHARED llama_jni.cpp)
target_compile_features(obywatel_llama PRIVATE cxx_std_17)
target_compile_options(obywatel_llama PRIVATE -fvisibility=hidden -fstack-protector-strong)
target_link_libraries(obywatel_llama PRIVATE llama)
# The distributed APK is a Debug build. Optimize only this inference component;
# retain the toolchain's -g and upstream Debug assertions for diagnostics.
foreach(runtime_target obywatel_llama llama ggml ggml-base ggml-cpu)
    target_compile_options(${runtime_target} PRIVATE $<$<CONFIG:Debug>:-O2>)
endforeach()
if(ANDROID)
    # Keep every LOAD segment compatible with Android's 16 KiB page devices.
    target_link_options(obywatel_llama PRIVATE
        -Wl,-z,max-page-size=16384 -Wl,-z,common-page-size=16384
        -Wl,-z,relro -Wl,-z,now -Wl,--exclude-libs,ALL)
else()
    # Allows the same JNI boundary to be checked with a host JVM in CI.
    find_package(JNI REQUIRED COMPONENTS JVM)
    target_include_directories(obywatel_llama PRIVATE ${JNI_INCLUDE_DIRS})
endif()
