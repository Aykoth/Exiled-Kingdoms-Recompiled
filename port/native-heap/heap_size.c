/* SPDX-License-Identifier: GPL-3.0-or-later
 * Over 128 MiB the helper uses direct memory, sparing the flexible pool that
 * HotSpot maps. Shared by the JVM, zlib, Mesa, SDL and libGDX pixmaps. */
#include <stddef.h>
extern const size_t ps5_opengl_heap_size;
const size_t ps5_opengl_heap_size = 512u * 1024u * 1024u;
