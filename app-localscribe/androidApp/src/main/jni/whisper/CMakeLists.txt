cmake_minimum_required(VERSION 3.10)

project(whisperlocalscribe)

# Debug mode makes ggml matrix math 50-100x slower (no -O3, no NEON, no LTO)
set(CMAKE_BUILD_TYPE Release CACHE STRING "Build type" FORCE)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

include(FetchContent)

FetchContent_Declare(
    whispercpp
    GIT_REPOSITORY https://github.com/ggerganov/whisper.cpp.git
    GIT_TAG master
)
FetchContent_GetProperties(whispercpp)
if(NOT whispercpp_POPULATED)
    FetchContent_Populate(whispercpp)
endif()

set(WHISPER_SRC_DIR ${whispercpp_SOURCE_DIR})

file(READ "${WHISPER_SRC_DIR}/CMakeLists.txt" MAIN_CMAKE_CONTENT)
string(REGEX MATCH "project\\(\"whisper\\.cpp\" VERSION ([0-9]+\\.[0-9]+\\.[0-9]+)\\)" VERSION_MATCH "${MAIN_CMAKE_CONTENT}")
if(CMAKE_MATCH_1)
    set(WHISPER_VERSION ${CMAKE_MATCH_1})
else()
    set(WHISPER_VERSION "unknown")
endif()
message(STATUS "Whisper version: ${WHISPER_VERSION}")

FetchContent_Declare(
    ggml
    SOURCE_DIR ${WHISPER_SRC_DIR}/ggml
)
FetchContent_MakeAvailable(ggml)

add_library(whisper SHARED
    jni.c
    ${WHISPER_SRC_DIR}/src/whisper.cpp
)

target_include_directories(whisper PRIVATE
    ${WHISPER_SRC_DIR}
    ${WHISPER_SRC_DIR}/include
    ${WHISPER_SRC_DIR}/src
    ${WHISPER_SRC_DIR}/ggml/include
    ${WHISPER_SRC_DIR}/ggml/src
)

target_compile_definitions(whisper PRIVATE GGML_USE_CPU WHISPER_VERSION="${WHISPER_VERSION}")

if (NOT ${CMAKE_BUILD_TYPE} STREQUAL "Debug")
    target_compile_options(whisper PRIVATE -O3 -fvisibility=hidden)
endif()

target_link_libraries(whisper log android ggml)
