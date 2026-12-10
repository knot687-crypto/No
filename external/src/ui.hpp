#pragma once
#include <imgui.h>

namespace ui {
	namespace color {
		inline constexpr ImU32 window = IM_COL32(10, 10, 11, 255);
		inline constexpr ImU32 card = IM_COL32(17, 17, 19, 255);
		inline constexpr ImU32 border = IM_COL32(32, 32, 36, 255);
		inline constexpr ImU32 track = IM_COL32(38, 38, 43, 255);
		inline constexpr ImU32 hover = IM_COL32(28, 28, 32, 255);
		inline constexpr ImU32 text = IM_COL32(236, 236, 239, 255);
		inline constexpr ImU32 muted = IM_COL32(128, 128, 137, 255);
		inline constexpr ImU32 faint = IM_COL32(70, 70, 77, 255);
		inline constexpr ImU32 accent = IM_COL32(244, 244, 245, 255);
		inline constexpr ImU32 good = IM_COL32(120, 220, 150, 255);
		inline constexpr ImU32 warn = IM_COL32(235, 190, 95, 255);
		inline constexpr ImU32 bad = IM_COL32(235, 95, 95, 255);
	}

	struct Fonts {
		ImFont* body = nullptr;
		ImFont* medium = nullptr;
		ImFont* small = nullptr;
		ImFont* title = nullptr;
	};

	Fonts& fonts();
	void setup(float dpiScale);
	float scale();

	// Exponential ease toward target, frame-rate independent, keyed by ImGui id.
	float animate(ImGuiID id, float target, float speed = 16.f);
	ImU32 mix(ImU32 a, ImU32 b, float t);

	bool beginCard(const char* title, float width);
	void endCard();

	bool toggle(const char* label, bool* value);
	bool sliderFloat(const char* label, float* value, float min, float max, const char* format);
	bool sliderInt(const char* label, int* value, int min, int max, const char* format);
	bool segmented(const char* label, int* value, const char* const items[], int count);
	bool chips(const char* label, int* mask, const char* const items[], int count);
	bool keybind(const char* label, int* key);
	bool button(const char* label, float width = 0.f);
	void infoRow(const char* label, const char* value, ImU32 valueColor = color::muted);
	bool tabs(int* value, const char* const items[], int count);

	const char* keyName(int vk);
}
