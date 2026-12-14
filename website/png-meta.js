/**
 * Binary PNG tEXt Chunk Metadata Encoder & Decoder (with real CRC-32)
 * Implements Snap Studio's PNG Chunk data integrity specification:
 * embeds workflow JSON inside exported PNG files and restores all parameters on drag-and-drop.
 */

const CRC_TABLE = (() => {
  const table = new Uint32Array(256);
  for (let n = 0; n < 256; n++) {
    let c = n;
    for (let k = 0; k < 8; k++) {
      c = (c & 1) ? (0xedb88320 ^ (c >>> 1)) : (c >>> 1);
    }
    table[n] = c >>> 0;
  }
  return table;
})();

function crc32(bytes) {
  let c = 0xffffffff;
  for (let i = 0; i < bytes.length; i++) {
    c = CRC_TABLE[(c ^ bytes[i]) & 0xff] ^ (c >>> 8);
  }
  return (c ^ 0xffffffff) >>> 0;
}

function uint32BE(val) {
  return new Uint8Array([
    (val >>> 24) & 0xff,
    (val >>> 16) & 0xff,
    (val >>> 8) & 0xff,
    val & 0xff
  ]);
}

function readUint32BE(buf, offset) {
  return (
    ((buf[offset] << 24) |
      (buf[offset + 1] << 16) |
      (buf[offset + 2] << 8) |
      buf[offset + 3]) >>> 0
  );
}

/**
 * Injects a standard PNG `tEXt` chunk ("snap_studio_meta\0<json>") before the IEND chunk.
 */
export async function embedMetadataInPng(pngDataUrl, metadataObject) {
  const res = await fetch(pngDataUrl);
  const srcBuf = new Uint8Array(await res.arrayBuffer());

  // Verify PNG signature
  if (srcBuf.length < 33 || srcBuf[0] !== 0x89 || srcBuf[1] !== 0x50) {
    return new Blob([srcBuf], { type: "image/png" });
  }

  const encoder = new TextEncoder();
  const keywordBytes = encoder.encode("snap_studio_meta");
  const jsonBytes = encoder.encode(JSON.stringify(metadataObject));
  const chunkData = new Uint8Array(keywordBytes.length + 1 + jsonBytes.length);
  chunkData.set(keywordBytes, 0);
  chunkData[keywordBytes.length] = 0; // Null separator per PNG spec
  chunkData.set(jsonBytes, keywordBytes.length + 1);

  const chunkType = encoder.encode("tEXt");
  const crcInput = new Uint8Array(4 + chunkData.length);
  crcInput.set(chunkType, 0);
  crcInput.set(chunkData, 4);
  const crc = crc32(crcInput);

  const fullChunk = new Uint8Array(4 + 4 + chunkData.length + 4);
  fullChunk.set(uint32BE(chunkData.length), 0);
  fullChunk.set(chunkType, 4);
  fullChunk.set(chunkData, 8);
  fullChunk.set(uint32BE(crc), 8 + chunkData.length);

  // Locate IEND chunk to insert cleanly before it
  let offset = 8;
  let iendOffset = srcBuf.length - 12;
  while (offset + 8 <= srcBuf.length) {
    const len = readUint32BE(srcBuf, offset);
    const type = String.fromCharCode(
      srcBuf[offset + 4],
      srcBuf[offset + 5],
      srcBuf[offset + 6],
      srcBuf[offset + 7]
    );
    if (type === "IEND") {
      iendOffset = offset;
      break;
    }
    offset += 12 + len;
  }

  const out = new Uint8Array(srcBuf.length + fullChunk.length);
  out.set(srcBuf.subarray(0, iendOffset), 0);
  out.set(fullChunk, iendOffset);
  out.set(srcBuf.subarray(iendOffset), iendOffset + fullChunk.length);
  return new Blob([out], { type: "image/png" });
}

/**
 * Extracts embedded `snap_studio_meta` JSON from a dropped/uploaded PNG file if present.
 */
export async function extractMetadataFromPngFile(file) {
  try {
    const buf = new Uint8Array(await file.arrayBuffer());
    if (buf.length < 33 || buf[0] !== 0x89 || buf[1] !== 0x50) return null;

    const decoder = new TextDecoder();
    let offset = 8;
    while (offset + 12 <= buf.length) {
      const len = readUint32BE(buf, offset);
      const type = String.fromCharCode(
        buf[offset + 4],
        buf[offset + 5],
        buf[offset + 6],
        buf[offset + 7]
      );
      if (type === "tEXt") {
        const data = buf.subarray(offset + 8, offset + 8 + len);
        const nullIdx = data.indexOf(0);
        if (nullIdx > 0) {
          const key = decoder.decode(data.subarray(0, nullIdx));
          if (key === "snap_studio_meta" || key === "parameters") {
            const raw = decoder.decode(data.subarray(nullIdx + 1));
            return JSON.parse(raw);
          }
        }
      }
      if (type === "IEND") break;
      offset += 12 + len;
    }
    return null;
  } catch {
    return null;
  }
}
