cmake_minimum_required(VERSION 3.20)
project(Onyx LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

include(FetchContent)

FetchContent_Declare(imgui
	GIT_REPOSITORY https://github.com/ocornut/imgui.git
	GIT_TAG v1.91.5
	GIT_SHALLOW TRUE)
FetchContent_MakeAvailable(imgui)

FetchContent_Declare(json
	URL https://github.com/nlohmann/json/releases/download/v3.11.3/json.tar.xz)
FetchContent_MakeAvailable(json)

add_executable(Onyx WIN32
	src/main.cpp
	src/memory.cpp
	src/offsets.cpp
	src/roblox.cpp
	src/triggerbot.cpp
	src/ui.cpp
	src/config.cpp
	src/calibrate.cpp
	${imgui_SOURCE_DIR}/imgui.cpp
	${imgui_SOURCE_DIR}/imgui_draw.cpp
	${imgui_SOURCE_DIR}/imgui_tables.cpp
	${imgui_SOURCE_DIR}/imgui_widgets.cpp
	${imgui_SOURCE_DIR}/backends/imgui_impl_win32.cpp
	${imgui_SOURCE_DIR}/backends/imgui_impl_dx11.cpp)

target_include_directories(Onyx PRIVATE src ${imgui_SOURCE_DIR} ${imgui_SOURCE_DIR}/backends)
target_link_libraries(Onyx PRIVATE nlohmann_json::nlohmann_json d3d11 dxgi dwmapi winhttp winmm)
target_compile_definitions(Onyx PRIVATE UNICODE _UNICODE NOMINMAX WIN32_LEAN_AND_MEAN)

if(MSVC)
	target_compile_options(Onyx PRIVATE /O2 /W3 /utf-8)
	set_property(TARGET Onyx PROPERTY MSVC_RUNTIME_LIBRARY "MultiThreaded$<$<CONFIG:Debug>:Debug>")
else()
	target_link_options(Onyx PRIVATE -static -municode)
endif()

# Ship the offsets dump next to the exe as the local fallback.
add_custom_command(TARGET Onyx POST_BUILD
	COMMAND ${CMAKE_COMMAND} -E copy_if_different
		${CMAKE_CURRENT_SOURCE_DIR}/offsets.json $<TARGET_FILE_DIR:Onyx>/offsets.json)
