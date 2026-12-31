// SPDX-License-Identifier: Apache-2.0
#include <utils/String8.h>
#include <cstring>

// Match the old ARM C++ member ABI. Let the compiler handle the return object.
using android::String8;
__attribute__((visibility("default")))
void crownSetPath(String8*, const char*) __asm__("_ZN7android7String811setPathNameEPKc");
__attribute__((visibility("default")))
String8 crownBasePath(const String8*) __asm__("_ZNK7android7String811getBasePathEv");

void crownSetPath(String8* self, const char* path) {
    if (!path) path = "";
    size_t n = std::strlen(path);
    if (n && path[n-1] == '/') --n;
    *self = String8(path, n);
}

String8 crownBasePath(const String8* self) {
    const char* path = self->c_str();
    const char* dot = std::strrchr(path, '.');
    const char* slash = std::strrchr(path, '/');
    if (!dot || (slash && dot < slash)) return *self;
    return String8(path, static_cast<size_t>(dot - path));
}
