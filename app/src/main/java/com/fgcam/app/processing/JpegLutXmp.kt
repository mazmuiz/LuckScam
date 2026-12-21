package com.fgcam.app.processing

import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets

/**
 * Writes LUT attribution into a JPEG XMP APP1 segment.
 * The LUT pixels themselves must already have been rendered before this call.
 */
object JpegLutXmp {
    private const val XMP_ID = "http://ns.adobe.com/xap/1.0/\u0000"

    fun inject(jpeg: ByteArray, lutName: String?, intensity: Float): ByteArray {
        if (lutName.isNullOrBlank() || jpeg.size < 4 ||
            (jpeg[0].toInt() and 0xff) != 0xff || (jpeg[1].toInt() and 0xff) != 0xd8
        ) return jpeg

        val safeName = lutName.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            .replace("\"", "&quot;").replace("'", "&apos;")
        val xml = """<?xpacket begin="﻿" id="W5M0MpCehiHzreSzNTczkc9d"?>
<x:xmpmeta xmlns:x="adobe:ns:meta/">
 <rdf:RDF xmlns:rdf="http://www.w3.org/1999/02/22-rdf-syntax-ns#">
  <rdf:Description xmlns:photonix="https://photonix.app/xmp/1.0/"
   photonix:LutName="$safeName" photonix:LutIntensity="${(intensity.coerceIn(0f,1f)*100f).toInt()}"/>
 </rdf:RDF>
</x:xmpmeta>
<?xpacket end="w"?>"""
        val id = XMP_ID.toByteArray(StandardCharsets.UTF_8)
        val payload = xml.toByteArray(StandardCharsets.UTF_8)
        val segmentLength = id.size + payload.size + 2
        if (segmentLength > 65535) return jpeg
        val out = ByteArrayOutputStream(jpeg.size + segmentLength + 2)
        out.write(jpeg, 0, 2)
        out.write(0xff); out.write(0xe1)
        out.write((segmentLength shr 8) and 0xff); out.write(segmentLength and 0xff)
        out.write(id); out.write(payload)
        out.write(jpeg, 2, jpeg.size - 2)
        return out.toByteArray()
    }
}
