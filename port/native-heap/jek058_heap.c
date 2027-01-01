/* SPDX-License-Identifier: GPL-3.0-or-later
 * JEK-058: link the PS5 OpenGL SDK's application heap, unmodified, as its native
 * consumer guide requires. The complete --wrap set is in link.rsp. Libc keeps
 * its own blocks; free/realloc route by address. */
#include "app_heap.c"
void jek058_heap_stats(char *text, size_t capacity) {
  snprintf(text, capacity,
           "state=%d size=%zu live=%zu peak=%zu blocks=%zu refused=%zu",
           atomic_load_explicit(&ps5_heap_state, memory_order_acquire), ps5_heap_size,
           atomic_load_explicit(&ps5_heap_live_bytes, memory_order_relaxed),
           atomic_load_explicit(&ps5_heap_peak_bytes, memory_order_relaxed),
           atomic_load_explicit(&ps5_heap_blocks, memory_order_relaxed),
           atomic_load_explicit(&ps5_heap_failures, memory_order_relaxed));
}
