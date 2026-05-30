package hu.borota.voiceclient

import java.text.Normalizer

/**
 * A Google Drive / Windows szinkron gyakran eltérő ékezetű mappaneveket használ
 * (pl. web: Raktar…, helyi: Raktár…). Összehasonlításhoz normalizáljuk a diakritikákat.
 */
object DriveNameUtils {

    fun foldForMatch(name: String): String {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return trimmed
        val nfd = Normalizer.normalize(trimmed, Normalizer.Form.NFD)
        return nfd.replace("\\p{M}+".toRegex(), "")
    }

    fun namesMatch(a: String, b: String): Boolean {
        if (a.equals(b, ignoreCase = true)) return true
        return foldForMatch(a).equals(foldForMatch(b), ignoreCase = true)
    }
}
