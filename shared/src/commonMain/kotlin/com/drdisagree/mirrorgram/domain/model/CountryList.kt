package com.drdisagree.MirrorGram.domain.model

data class CountryList(
    val countries: List<Country>,
    val detected: Country?
)

