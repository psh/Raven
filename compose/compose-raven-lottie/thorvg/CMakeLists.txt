# ThorVG for compose-raven-lottie: a static library of the CPU engine, the Lottie loader and the C API
# only, built from the pinned source that compose-raven-lottie/build.gradle.kts downloads.
#
# ThorVG builds with Meson; this script follows its meson.build files (version 1.1.4) for the parts
# kept, so the build needs only CMake, which libraven's build needs anyway. Left out: the SVG, TTF,
# PNG, JPG, WebP and GIF loaders, the GL and WebGPU engines, the savers, the task scheduler's threads,
# OpenMP and Lottie expressions (JerryScript). Logging is off. SIMD: NEON on arm64, none elsewhere.

cmake_minimum_required(VERSION 3.16)
project(compose_raven_thorvg CXX)

if(NOT THORVG_SOURCE_DIR)
	message(FATAL_ERROR "THORVG_SOURCE_DIR: the extracted ThorVG source")
endif()
if(NOT THORVG_VERSION)
	message(FATAL_ERROR "THORVG_VERSION: the version of the source")
endif()

set(CMAKE_CXX_STANDARD 14)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_POSITION_INDEPENDENT_CODE ON)

set(S ${THORVG_SOURCE_DIR}/src)

# config.h, as meson.build's configuration_data() would write it for these options.
set(CONFIG "#define THORVG_VERSION_STRING \"${THORVG_VERSION}\"\n")
string(APPEND CONFIG "#define THORVG_CPU_ENGINE_SUPPORT 1\n")
string(APPEND CONFIG "#define THORVG_PARTIAL_RENDER_SUPPORT 1\n")
string(APPEND CONFIG "#define THORVG_LOTTIE_LOADER_SUPPORT 1\n")
string(APPEND CONFIG "#define THORVG_CAPI_BINDING_SUPPORT 1\n")
string(APPEND CONFIG "#define THORVG_FILE_IO_SUPPORT 1\n")
string(APPEND CONFIG "#define WIN32_LEAN_AND_MEAN 1\n")

set(NEON OFF)
if(CMAKE_SYSTEM_PROCESSOR MATCHES "^(arm64|aarch64|ARM64)$" OR CMAKE_OSX_ARCHITECTURES STREQUAL "arm64")
	set(NEON ON)
	string(APPEND CONFIG "#define THORVG_NEON_SUPPORT 1\n")
endif()
file(WRITE ${CMAKE_CURRENT_BINARY_DIR}/generated/config.h "${CONFIG}")

set(SOURCES
	${S}/common/tvgArray.cpp ${S}/common/tvgCompressor.cpp ${S}/common/tvgMath.cpp ${S}/common/tvgStr.cpp
	${S}/renderer/tvgAccessor.cpp ${S}/renderer/tvgAnimation.cpp ${S}/renderer/tvgCanvas.cpp
	${S}/renderer/tvgFill.cpp ${S}/renderer/tvgInitializer.cpp ${S}/renderer/tvgLoaderMgr.cpp
	${S}/renderer/tvgPaint.cpp ${S}/renderer/tvgPicture.cpp ${S}/renderer/tvgRender.cpp
	${S}/renderer/tvgSaver.cpp ${S}/renderer/tvgScene.cpp ${S}/renderer/tvgShape.cpp
	${S}/renderer/tvgTaskScheduler.cpp ${S}/renderer/tvgText.cpp
	${S}/renderer/cpu_engine/tvgSwBlendOp.cpp ${S}/renderer/cpu_engine/tvgSwFill.cpp
	${S}/renderer/cpu_engine/tvgSwImage.cpp ${S}/renderer/cpu_engine/tvgSwMemPool.cpp
	${S}/renderer/cpu_engine/tvgSwPostEffect.cpp ${S}/renderer/cpu_engine/tvgSwRaster.cpp
	${S}/renderer/cpu_engine/tvgSwRasterCore.cpp ${S}/renderer/cpu_engine/tvgSwRenderer.cpp
	${S}/renderer/cpu_engine/tvgSwRle.cpp ${S}/renderer/cpu_engine/tvgSwShape.cpp
	${S}/renderer/cpu_engine/tvgSwStroke.cpp ${S}/renderer/cpu_engine/tvgSwUtil.cpp
	${S}/modules/raw/tvgRawLoader.cpp
	${S}/modules/lottie/tvgLottieAnimation.cpp ${S}/modules/lottie/tvgLottieBuilder.cpp
	${S}/modules/lottie/tvgLottieExpressions.cpp ${S}/modules/lottie/tvgLottieInterpolator.cpp
	${S}/modules/lottie/tvgLottieLoader.cpp ${S}/modules/lottie/tvgLottieModel.cpp
	${S}/modules/lottie/tvgLottieModifier.cpp ${S}/modules/lottie/tvgLottieParserHandler.cpp
	${S}/modules/lottie/tvgLottieParser.cpp ${S}/modules/lottie/tvgLottieProperty.cpp
	${S}/bindings/capi/tvgCapi.cpp
)
if(NEON)
	list(APPEND SOURCES ${S}/renderer/cpu_engine/tvgSwRasterSimd.cpp)
endif()

add_library(thorvg STATIC ${SOURCES})
target_include_directories(thorvg PRIVATE
	${CMAKE_CURRENT_BINARY_DIR}/generated ${THORVG_SOURCE_DIR}/inc ${S}/common ${S}/renderer
	${S}/renderer/cpu_engine ${S}/modules ${S}/modules/raw ${S}/modules/lottie ${S}/bindings/capi)
target_compile_definitions(thorvg PRIVATE TVG_STATIC NDEBUG)
if(WIN32)
	target_compile_definitions(thorvg PRIVATE NOMINMAX)
endif()
if(NOT MSVC)
	# as src/meson.build: no exceptions or RTTI, hidden symbols but for the API
	target_compile_options(thorvg PRIVATE -O3 -Wno-unknown-pragmas -fno-exceptions -fno-rtti
		-fno-stack-protector -fno-math-errno -fno-unwind-tables -fno-asynchronous-unwind-tables)
	set_target_properties(thorvg PROPERTIES CXX_VISIBILITY_PRESET hidden)
endif()
