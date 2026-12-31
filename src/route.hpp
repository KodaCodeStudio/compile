#pragma once
#include <optional>
#include <vector>
#include <algorithm>
#include <string>
#include <cstdint>

namespace routing {
using Id = unsigned;
enum class Kind { Other, InternalMic, JackMic, Speaker, JackPlayback };
struct Pin {
    Id id;
    Kind kind;
    bool connected;
    bool active;
    unsigned location;
};
struct Switch {
    Id id;
    bool input;
    Id selected;
    std::vector<Id> links;
};
struct Change { Id control, before, after; bool input; };
struct Plan {
    Id jack;
    std::vector<Change> changes;
};
inline const Pin* unique(const std::vector<Pin>& pins, Kind k) {
    const Pin* result = nullptr;
    for (auto& p : pins) if (p.kind == k) {
        if (result) return nullptr;
        result = &p;
    }
    return result;
}
inline std::optional<Plan> decide(const std::vector<Pin>& pins,
                                  const std::vector<Switch>& switches) {
    auto mic = unique(pins, Kind::JackMic);
    auto out = unique(pins, Kind::JackPlayback);
    auto speaker = unique(pins, Kind::Speaker);
    auto internal = unique(pins, Kind::InternalMic);
    if (!mic || !out || !speaker || !speaker->active ||
        !mic->connected || !out->connected || !mic->active ||
        mic->location != out->location) return {};
    Plan plan{mic->id, {}};
    bool seenInput = false, seenOutput = false;
    for (auto& sw : switches) {
        auto has = [&](Id id) {
            return std::find(sw.links.begin(), sw.links.end(), id) != sw.links.end();
        };
        if (!has(sw.input ? mic->id : out->id)) continue;
        bool& seen = sw.input ? seenInput : seenOutput;
        if (seen || sw.links.size() != 2 || !has(sw.selected)) return {};
        seen = true;
        if (sw.input && !internal) return {};
        Id from = sw.input ? internal->id : out->id;
        Id to = sw.input ? mic->id : speaker->id;
        if (!has(from) || !has(to) || from == to) return {};
        if (sw.selected == from) plan.changes.push_back({sw.id,from,to,sw.input});
    }
    if (!seenOutput) return {};
    // Set capture first, so a failed capture switch never redirects playback.
    if (plan.changes.size() == 2 && !plan.changes.front().input)
        std::reverse(plan.changes.begin(),plan.changes.end());
    return plan;
}

// A failed read is unknown, not a disconnect. Keep ownership until retry.
// A different selection belongs to the user/driver and must be left alone.
template<class Read, class Write>
bool restore(std::vector<Change>& owned, Read read, Write write) {
    for (auto i = owned.size(); i > 0; --i) {
        auto c = owned[i-1];
        auto now = read(c);
        if (!now) continue;
        if (*now == c.after) {
            write(c,c.before);
            now = read(c);
            if (!now || *now == c.after) continue;
        }
        owned.erase(owned.begin() + (i-1));
    }
    return owned.empty();
}
template<class Read, class Write>
bool apply(const Plan& plan, std::vector<Change>& owned, Read read, Write write) {
    if (!owned.empty()) return false;
    owned.reserve(plan.changes.size());
    for (auto c : plan.changes) {
        if (read(c) != c.before) { restore(owned,read,write); return false; }
        owned.push_back(c);
        if (!write(c,c.after) || read(c) != c.after) {
            restore(owned,read,write);
            return false;
        }
    }
    return true;
}
}
