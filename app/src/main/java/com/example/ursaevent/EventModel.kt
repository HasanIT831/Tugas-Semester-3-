package com.example.ursaevent

import com.google.firebase.Timestamp

data class EventModel(
    val id: String = "",
    val nama: String = "",
    val deskripsi: String = "",
    val gambarBase64: String = "",
    val harga: Long = 0,
    val stok: Long = 0,
    val tanggalMulai: String = "",
    val tanggalAkhir: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

// -----------------------------
// Transaction model dipindahkan ke sini
// -----------------------------
data class TransactionModel(
    val id: String = "",
    val namaPembeli: String = "",
    val alamat: String = "",
    val tanggalLahir: String = "",
    val nik: String = "",
    val namaEvent: String = "",
    val buktiBase64: String = "",
    val tanggalTransaksi: String = "",
    val payment: String = ""
)
