// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr
// Reads the samples in launcher_config.txt with the parser that runs in the launcher.
// HomeLauncherNativeConfigTest.kt checks that Kotlin writes the same bytes. Run from the repository root:
//   c++ -std=c++20 -Wall -Wextra -Werror tools/tests/launcher_config_test.cpp -o /tmp/launcher_config_test
//   /tmp/launcher_config_test tools/tests/launcher_config.txt
#include "../../app/src/main/cpp/targets/home/folder_spacing.h"

#include <cstdio>
#include <cstdlib>
#include <fstream>
#include <map>
#include <string>
#include <vector>

namespace {
#define CHECK(condition) \
    do { if (!(condition)) { std::fprintf(stderr, "line %d: %s\n", __LINE__, #condition); std::exit(1); } } while (0)

using Bytes = std::vector<std::byte>;
using Values = std::array<int32_t, 15>;
constexpr Values kStockGlass{100, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -100};

std::map<std::string, Bytes> read_samples(const char *path) {
    std::ifstream file(path);
    CHECK(file.good());
    std::map<std::string, Bytes> samples;
    for (std::string line; std::getline(file, line);) {
        if (line.empty() || line[0] == '#') continue;
        const auto space = line.find(' ');
        CHECK(space != std::string::npos && (line.size() - space - 1) % 8 == 0);
        auto &bytes = samples[line.substr(0, space)];
        for (size_t i = space + 1; i < line.size(); i += 2)
            bytes.push_back(static_cast<std::byte>(std::stoul(line.substr(i, 2), nullptr, 16)));
    }
    return samples;
}

// The launcher reads the tail first and the material from what is left in front of it.
folder_spacing::MaterialSettings read_material(const Bytes &bytes) {
    const auto tail = folder_spacing::read_launcher_config_tail(bytes);
    return folder_spacing::read_material_settings(std::span(bytes).first(tail.core_size));
}

// The Dock background is gone: its record keeps its place, always switched off.
void check_dock_background_off(const folder_spacing::MaterialSettings &material) {
    CHECK(!material.native_dock_enabled);
    CHECK(material.native_dock_style == 1 && material.native_dock_radius == 30 && material.native_dock_padding == 25);
    CHECK(material.native_dock_height == 150 && material.native_dock_bottom == 15);
    CHECK(material.dock_glass.enabled == material.desktop_glass.enabled);
    CHECK(material.dock_glass.values == material.desktop_glass.values);
}
} // namespace

int main(int argc, char **argv) {
    CHECK(argc == 2);
    const auto samples = read_samples(argv[1]);
    CHECK(samples.size() == 4);
    for (const auto &[name, bytes] : samples) {
        check_dock_background_off(read_material(bytes));
        // The recents clear button and folder grid settings are gone: no feature is listed, row spacing stays off.
        CHECK(folder_spacing::word(bytes, 8) == 0 && folder_spacing::word(bytes, 12) == 0);
        CHECK(!folder_spacing::read_settings(bytes).enabled);
    }

    const auto &defaults = samples.at("defaults");
    CHECK(defaults.size() == 264);
    CHECK(!read_material(defaults).enabled && !read_material(defaults).dock_enabled);
    CHECK(!read_material(defaults).full_glass_present);
    CHECK(!folder_spacing::read_multi_split_settings(defaults).enabled);

    const auto &stock = samples.at("stock_glass");
    CHECK(stock.size() == defaults.size() + 136);
    CHECK(read_material(stock).full_glass_present && !read_material(stock).desktop_glass.enabled);
    CHECK(read_material(stock).desktop_glass.values == kStockGlass);

    const auto material = read_material(samples.at("material"));
    CHECK(material.enabled && !material.full_glass_present);
    CHECK((material.percent == std::array<uint32_t, 6>{10, 20, 30, 40, 50, 60}));
    CHECK(material.dock_enabled && material.dock_offset == -12);

    const auto &everything = samples.at("everything");
    CHECK(folder_spacing::read_multi_split_settings(everything).enabled);
    const auto all = read_material(everything);
    CHECK(!all.enabled && all.dock_enabled && all.dock_offset == 30);
    CHECK(all.full_glass_present && all.desktop_glass.enabled);
    CHECK((all.desktop_glass.values == Values{90, -10, 20, 30, 40, 50, 60, 70, 80, -90, 15, -150, 25, 35, -45}));
    const auto tail = folder_spacing::read_launcher_config_tail(everything);
    CHECK(tail.widgets == 7 && tail.folder_fullscreen_blur == -32 && tail.folder_viewport == 2);
    CHECK(tail.appearance.icon_tenths == 15 && tail.appearance.radius == -20 && tail.appearance.blur == 25);
    CHECK(tail.menu.blur == -5 && tail.menu.dim == 60 && tail.menu.glass.enabled && tail.menu.color_mode == 3);
    CHECK((tail.menu.glass.values == Values{110, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14}));
    std::puts("launcher config: ok");
}
