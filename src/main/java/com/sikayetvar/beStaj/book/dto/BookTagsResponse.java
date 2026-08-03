package com.sikayetvar.beStaj.book.dto;

import java.util.List;

/**
 * Bir kitap için üretilen anahtar kelime/etiket önerilerini taşır.
 *
 * @param tags kitaba ait 3 anahtar kelime/etiket
 */
public record BookTagsResponse(List<String> tags) {
}
