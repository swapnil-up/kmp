cmake_minimum_required(VERSION 3.22)

project(whisperlocalscribe C CXX)

# Debug mode makes ggml matrix math 50-100x slower (no -O3, no NEON, no LTO)
set(CMAKE_BUILD_TYPE Release CACHE STRING "Build type" FORCE)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

include(FetchContent)

# ---------------------------------------------------------------------------
# whisper.cpp
#
# Upstream is consumed as a CMake project rather than by listing its source
# files here. The earlier version of this file compiled `src/whisper.cpp` by
# hand, which meant every upstream release that added a translation unit broke
# the build — v1.9.6 added `src/aneforge/whisper-aneforge.cpp` and the link
# failed with undefined `whisper_aneforge_*` symbols. Upstream's own
# `src/CMakeLists.txt` lists its sources, and `add_subdirectory` uses that
# list, so upstream can add files without this build breaking.
#
# The version is pinned to a release tag rather than a branch. A moving
# target means the build can break without any commit here, which is exactly
# what happened before.
#
# The variable is named `WHISPER_CPP_TAG` rather than `WHISPER_VERSION`
# because upstream's own CMakeLists uses `WHISPER_VERSION` for the library
# version string it reports, and the two would shadow each other.
set(WHISPER_CPP_TAG "v1.9.6")

# Static libraries, so the whisper and ggml code is linked into this app's
# own shared library rather than shipped as a set of separate .so files.
# Upstream defaults this to ON, which would produce `libwhisper.so`,
# `libggml.so`, and friends as separate APK entries.
set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)

# Upstream reports "1.9.6-dev" for its own builds unless this is turned off.
# A tagged release should report the release version.
set(WHISPER_BUILD_IS_DEV OFF CACHE BOOL "" FORCE)

# Upstream's warning set includes `-Werror=implicit-int` and
# `-Werror=implicit-function-declaration`, which the NDK toolchain trips over
# in upstream's own sources. The warnings are not the point of this build.
set(WHISPER_ALL_WARNINGS OFF CACHE BOOL "" FORCE)

# Only the library is needed. These default to off when whisper.cpp is
# included as a subproject rather than built standalone, but they are set
# explicitly so an upstream default change cannot pull a test suite or a
# server binary into the Android build.
set(WHISPER_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(WHISPER_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(WHISPER_BUILD_SERVER OFF CACHE BOOL "" FORCE)

# The ANEForge encoder backend is Apple-only and gated behind the
# `ANEFORGE_ENCODER` environment variable at runtime. Leaving it off keeps
# the Apple frameworks out of the Android build.
set(WHISPER_COREML OFF CACHE BOOL "" FORCE)

# ggml links against OpenMP by default, which adds `libomp.so` as a runtime
# dependency of the APK. whisper.cpp drives its own thread pool and passes
# `n_threads` to the API, so OpenMP buys nothing here and the extra library
# is one more native artefact to ship.
set(GGML_OPENMP OFF CACHE BOOL "" FORCE)

FetchContent_Declare(
    whispercpp
    GIT_REPOSITORY https://github.com/ggml-org/whisper.cpp.git
    GIT_TAG ${WHISPER_CPP_TAG}
    GIT_SHALLOW TRUE
)

# This runs upstream's top-level CMakeLists.txt, which defines the `whisper`
# and `ggml` targets with all of their sources.
FetchContent_MakeAvailable(whispercpp)

if(NOT TARGET whisper)
    message(FATAL_ERROR "whisper.cpp did not define the `whisper` target")
endif()

# Upstream sets `WHISPER_VERSION` inside its own directory scope, so it does
# not propagate back up to this file. The version it actually compiled is
# recorded in the cache instead, so it can be confirmed from the build
# directory (`grep WHISPER /path/to/.cxx/.../CMakeCache.txt`).
set(WHISPER_VERSION_USED "${WHISPER_CPP_TAG}" CACHE STRING "whisper.cpp version in use" FORCE)

# ---------------------------------------------------------------------------
# The app's JNI bridge
#
# A separate shared library from upstream's `whisper` target so the JNI
# entry points and the whisper implementation can be built independently, and
# so `System.loadLibrary("whisper")` keeps finding a single library.
#
# The target is named `whisper_jni` because upstream already owns the name
# `whisper` for its own library. The shared library's *file* name is still
# `libwhisper.so` — `System.loadLibrary("whisper")` loads by file name, not
# by CMake target name — so the Kotlin side needs no change.
# ---------------------------------------------------------------------------
add_library(whisper_jni SHARED jni.c)

set_target_properties(whisper_jni PROPERTIES OUTPUT_NAME "whisper")

target_link_libraries(whisper_jni PRIVATE whisper)

# `jni.c` uses `__android_log_print` from the NDK's `liblog`.
target_link_libraries(whisper_jni PRIVATE log)
