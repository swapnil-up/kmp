package com.kmp.modelstore

/**
 * The Whisper GGML models that ship with the catalog.
 *
 * The files are published on Hugging Face by the whisper.cpp author and are
 * readable without an account or a token. They are the same files the
 * whisper.cpp download script fetches.
 *
 * The sizes and checksums below were taken from the Hugging Face API, where
 * the `lfs.oid` field is the SHA-256 of the file. They are verified on every
 * download, so a stale or wrong checksum surfaces as a failed download rather
 * than a corrupt model at inference time.
 */
object WhisperModels {

    /**
     * The largest model. The most accurate, and the largest download.
     */
    val SMALL = ModelManifest(
        id = "whisper-small",
        version = "1",
        url = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-small.bin",
        sha256 = "1be3a9b2063867b937e64e2ec7483364a79917e157fa98c5d94b5c1fffea987b",
        sizeBytes = 487_601_967,
        filename = "ggml-small.bin",
    )

    /**
     * The middle model. A reasonable default for most phones.
     */
    val BASE = ModelManifest(
        id = "whisper-base",
        version = "1",
        url = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-base.bin",
        sha256 = "60ed5bc3dd14eea856493d334349b405782ddcaf0028d4b5df4088345fba2efe",
        sizeBytes = 147_951_465,
        filename = "ggml-base.bin",
    )

    /**
     * The smallest model. Fastest, and the smallest download.
     */
    val TINY = ModelManifest(
        id = "whisper-tiny",
        version = "1",
        url = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-tiny.bin",
        sha256 = "be07e048e1e599ad46341c8d2a135645097a538221678b7acdd1b1919c6e1b21",
        sizeBytes = 77_691_713,
        filename = "ggml-tiny.bin",
    )

    /**
     * Every model, smallest first.
     *
     * The order is the order they are offered in: a user picking a model
     * sees the cheap one first and works up.
     */
    val ALL = listOf(TINY, BASE, SMALL)

    /**
     * The model used when the user has not chosen one.
     */
    val DEFAULT = BASE
}
