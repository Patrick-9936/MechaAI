cmake_minimum_required(VERSION 3.22.1)
project(voidshield C)

add_library(voidshield SHARED voidshield.c)
target_compile_options(voidshield PRIVATE -O2 -fvisibility=hidden)
target_link_libraries(voidshield log)
