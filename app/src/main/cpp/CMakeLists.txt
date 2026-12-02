cmake_minimum_required(VERSION 3.22.1)
project("m8sunshine")

add_library(native-lib SHARED
    jni_bridge.cpp
    kernel_exploit.c
    blk.c
)

add_executable(shroot
    shroot.c
    kernel_exploit.c
)
set_target_properties(shroot PROPERTIES PREFIX "lib" SUFFIX ".so")

find_library(log-lib log)
target_link_libraries(native-lib ${log-lib})
target_link_libraries(shroot ${log-lib})
