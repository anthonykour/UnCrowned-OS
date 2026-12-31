// SPDX-License-Identifier: Apache-2.0
// Experimental legacy ABI for the 32-bit Crown camera process only.
#include <utils/String8.h>
#include <utils/KeyedVector.h>
#include <cstdlib>
#include <cerrno>
#include <climits>

namespace android {
class __attribute__((visibility("default"))) PropertyMap {
    KeyedVector<String8, String8> entries;
public:
    PropertyMap();
    ~PropertyMap();
    void clear();
    void addProperty(const String8&, const String8&);
    bool hasProperty(const String8&) const;
    bool tryGetProperty(const String8&, String8&) const;
    bool tryGetProperty(const String8&, int&) const;
    bool tryGetProperty(const String8&, float&) const;
    bool tryGetProperty(const String8&, bool&) const;
};
PropertyMap::PropertyMap() = default;
PropertyMap::~PropertyMap() = default;
void PropertyMap::clear() { entries.clear(); }
void PropertyMap::addProperty(const String8& k, const String8& v) { entries.add(k,v); }
bool PropertyMap::hasProperty(const String8& k) const { return entries.indexOfKey(k)>=0; }
bool PropertyMap::tryGetProperty(const String8& k, String8& out) const {
    const auto i = entries.indexOfKey(k);
    if (i < 0) return false;
    out = entries.valueAt(i);
    return true;
}
bool PropertyMap::tryGetProperty(const String8& k, int& out) const {
    String8 s;
    if (!tryGetProperty(k,s)) return false;
    const char* p = s.c_str();
    char* end = nullptr;
    errno = 0;
    const long n = std::strtol(p,&end,10);
    if (p == end || *end || errno == ERANGE || n < INT_MIN || n > INT_MAX) return false;
    out = static_cast<int>(n);
    return true;
}
bool PropertyMap::tryGetProperty(const String8& k, bool& out) const {
    int n;
    if (!tryGetProperty(k,n)) return false;
    out = n != 0;
    return true;
}
bool PropertyMap::tryGetProperty(const String8& k, float& out) const {
    String8 s;
    if (!tryGetProperty(k,s)) return false;
    const char* p = s.c_str();
    char* end = nullptr;
    errno = 0;
    const float n = std::strtof(p,&end);
    if (p == end || *end || errno == ERANGE) return false;
    out = n;
    return true;
}
}
