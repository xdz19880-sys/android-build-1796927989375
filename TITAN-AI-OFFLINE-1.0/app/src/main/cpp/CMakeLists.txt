
cmake_minimum_required(VERSION 3.22.1)

project(titan_llama LANGUAGES C CXX)

# ==========================================
# C++ Configuration
# ==========================================

set(CMAKE_C_STANDARD 11)
set(CMAKE_C_STANDARD_REQUIRED ON)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# ==========================================
# Android CPU Configuration
# ==========================================

set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)

set(LLAMA_BUILD_COMMON OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_SERVER OFF CACHE BOOL "" FORCE)

set(GGML_OPENMP OFF CACHE BOOL "" FORCE)
set(GGML_LLAMAFILE OFF CACHE BOOL "" FORCE)
set(GGML_NATIVE OFF CACHE BOOL "" FORCE)
set(GGML_CPU_KLEIDIAI OFF CACHE BOOL "" FORCE)

set(LLAMA_CURL OFF CACHE BOOL "" FORCE)
set(LLAMA_OPENSSL OFF CACHE BOOL "" FORCE)

# ==========================================
# Download llama.cpp automatically
# ==========================================

include(FetchContent)

FetchContent_Declare(
    llama_cpp
    GIT_REPOSITORY https://github.com/ggml-org/llama.cpp.git
    GIT_TAG master
    GIT_SHALLOW TRUE
    GIT_SUBMODULES_RECURSE TRUE
)

FetchContent_MakeAvailable(llama_cpp)

# ==========================================
# Enable C++ Exceptions
# ==========================================

foreach(target_name
    llama
    ggml
    ggml-base
    ggml-cpu
)
    if(TARGET ${target_name})
        target_compile_options(
            ${target_name}
            PRIVATE
            -fexceptions
        )
    endif()
endforeach()

# ==========================================
# JNI Native Library
# ==========================================

add_library(
    titan_llama
    SHARED
    titan_jni.cpp
)

target_compile_options(
    titan_llama
    PRIVATE
    -fexceptions
)

# ==========================================
# Include Directories
# ==========================================

target_include_directories(
    titan_llama
    PRIVATE
    "${llama_cpp_SOURCE_DIR}/include"
)

# ==========================================
# Link Libraries
# ==========================================

target_link_libraries(
    titan_llama
    PRIVATE
    llama
    android
    log
)

# ==========================================
# Build Configuration Complete
# ==========================================

message(STATUS "TITAN AI: llama.cpp configured")
message(STATUS "TITAN AI: C++ exceptions enabled")
message(STATUS "TITAN AI: Android native library ready")
