cmake_minimum_required(VERSION 3.22.1)
project(fgcam_native CXX)

add_library(fgcam_native SHARED fgcam_native.cpp)

target_compile_options(fgcam_native PRIVATE -O3 -fvisibility=hidden -Wall)

find_library(log-lib log)
find_library(jnigraphics-lib jnigraphics)

target_link_libraries(fgcam_native ${log-lib} ${jnigraphics-lib})
