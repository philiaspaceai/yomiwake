# Mesin kamus: hoshidicts (GPL-3.0, Manhhao) dengan jembatan JNI kecil.
cmake_minimum_required(VERSION 3.22.1)
cmake_policy(SET CMP0077 NEW)
project(yomiwake LANGUAGES C CXX)
set(CMAKE_CXX_STANDARD 23)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_POSITION_INDEPENDENT_CODE ON)
if(NOT CMAKE_BUILD_TYPE)
  set(CMAKE_BUILD_TYPE Release)
endif()

set(HD ${CMAKE_CURRENT_SOURCE_DIR}/hoshidicts)
set(ZSTD_BUILD_PROGRAMS OFF CACHE BOOL "")
set(ZSTD_BUILD_TESTS OFF CACHE BOOL "")
set(ZSTD_BUILD_SHARED OFF CACHE BOOL "")
set(ZSTD_BUILD_STATIC ON CACHE BOOL "")
set(LIBDEFLATE_BUILD_SHARED_LIB OFF CACHE BOOL "")
set(LIBDEFLATE_BUILD_GZIP OFF CACHE BOOL "")
add_subdirectory(${HD}/external/glaze EXCLUDE_FROM_ALL)
add_subdirectory(${HD}/external/zstd EXCLUDE_FROM_ALL)
add_subdirectory(${HD}/external/unordered_dense EXCLUDE_FROM_ALL)
add_subdirectory(${HD}/external/libdeflate EXCLUDE_FROM_ALL)

# lookup.cpp diganti cari.cpp (lihat keterangan di berkasnya).
file(GLOB INGATAN ${HD}/src/memory/*.cpp)
add_library(hoshi STATIC
  ${HD}/src/hash/hash.cpp ${HD}/src/hash/bloom.cpp ${HD}/src/json/yomitan_parser.cpp
  ${HD}/src/text_processor/text_processor.cpp ${HD}/src/deinflector.cpp ${HD}/src/query.cpp ${INGATAN} cari.cpp)
target_include_directories(hoshi PUBLIC ${HD}/include ${HD}/src ${HD}/external/utfcpp/source ${HD}/external/xxHash)
target_link_libraries(hoshi PUBLIC glaze::glaze libzstd_static unordered_dense)

find_package(JNI REQUIRED)
add_library(yomiwake SHARED jembatan.cpp)
target_include_directories(yomiwake PRIVATE ${JNI_INCLUDE_DIRS})
target_link_libraries(yomiwake PRIVATE hoshi)

add_executable(impor impor.cpp ${HD}/src/importer.cpp ${HD}/src/zip/zip.cpp)
target_link_libraries(impor PRIVATE hoshi libdeflate_static)
