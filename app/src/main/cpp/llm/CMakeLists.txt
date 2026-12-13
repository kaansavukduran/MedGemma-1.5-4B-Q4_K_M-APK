cmake_minimum_required(VERSION 3.22)
project(sdllm LANGUAGES C CXX)
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_POSITION_INDEPENDENT_CODE ON)
set(CMAKE_CXX_VISIBILITY_PRESET hidden)
set(CMAKE_C_VISIBILITY_PRESET hidden)
set(CMAKE_VISIBILITY_INLINES_HIDDEN ON)
foreach(option BUILD_SHARED_LIBS LLAMA_BUILD_COMMON LLAMA_BUILD_TOOLS LLAMA_BUILD_EXAMPLES
        LLAMA_BUILD_TESTS LLAMA_BUILD_SERVER GGML_NATIVE GGML_OPENMP GGML_CPU_REPACK
        GGML_LLAMAFILE GGML_BACKEND_DL GGML_ALL_WARNINGS LLAMA_ALL_WARNINGS GGML_CCACHE)
    set(${option} OFF CACHE BOOL "" FORCE)
endforeach()
# Target the Xiaomi 11T (Cortex A78/A55). Keep the JNI entry points baseline ARM64.
if(ANDROID)
    set(GGML_CPU_ARM_ARCH "armv8.2-a+dotprod" CACHE STRING "" FORCE)
endif()
add_subdirectory("${LLAMA_SOURCE_DIR}" llama EXCLUDE_FROM_ALL)
# Amortize parsing the shared headers for the model graph definitions.
get_target_property(llama_sources llama SOURCES)
foreach(source IN LISTS llama_sources)
    if(NOT source MATCHES "^models/")
        set_source_files_properties("${LLAMA_SOURCE_DIR}/src/${source}" TARGET_DIRECTORY llama
            PROPERTIES SKIP_UNITY_BUILD_INCLUSION ON)
    endif()
endforeach()
set_target_properties(llama PROPERTIES UNITY_BUILD ON UNITY_BUILD_BATCH_SIZE 14)
add_library(sdllm SHARED llm.cpp)
set(LLAMA_INSTALL_VERSION 0.0.0)
add_subdirectory("${LLAMA_SOURCE_DIR}/tools/mtmd" mtmd EXCLUDE_FROM_ALL)
target_link_libraries(sdllm PRIVATE llama mtmd)
target_link_options(sdllm PRIVATE "-Wl,--version-script=${CMAKE_CURRENT_SOURCE_DIR}/exports.map"
    "-Wl,-z,max-page-size=16384" "-Wl,--exclude-libs,ALL" "-Wl,--gc-sections")
set_property(TARGET sdllm APPEND PROPERTY LINK_DEPENDS "${CMAKE_CURRENT_SOURCE_DIR}/exports.map")
