#!/usr/bin/env python3
"""Inject a <uses-permission android:name="..."/> into binary AndroidManifest.xml (AXML)."""
import struct
import sys

RES_XML_TYPE = 0x0003
RES_STRING_POOL_TYPE = 0x0001
RES_XML_START_ELEMENT_TYPE = 0x0102
RES_XML_END_ELEMENT_TYPE = 0x0103
UTF8_FLAG = 1 << 8
TYPE_STRING = 0x03


def _read_u16_str(buf: bytes, off: int) -> str:
    (n,) = struct.unpack_from("<H", buf, off)
    raw = buf[off + 2 : off + 2 + n * 2]
    return raw.decode("utf-16le")


def _read_u8_str(buf: bytes, off: int) -> str:
    def read_len(pos):
        b = buf[pos]
        if b & 0x80:
            return ((b & 0x7F) << 8) | buf[pos + 1], pos + 2
        return b, pos + 1

    _, pos = read_len(off)
    blen, pos = read_len(pos)
    return buf[pos : pos + blen].decode("utf-8")


def _encode_u16_str(s: str) -> bytes:
    enc = s.encode("utf-16le")
    return struct.pack("<H", len(enc) // 2) + enc + b"\x00\x00"


def _encode_u8_str(s: str) -> bytes:
    def enc_len(n):
        if n >= 0x80:
            return bytes([(n >> 8) | 0x80, n & 0xFF])
        return bytes([n])

    enc = s.encode("utf-8")
    return enc_len(len(s)) + enc_len(len(enc)) + enc + b"\x00"


def inject_permission(data: bytes, perm: str) -> bytes:
    ftype, fhdr, fsize = struct.unpack_from("<HHI", data, 0)
    if ftype != RES_XML_TYPE:
        raise ValueError(f"Not an AXML file (type=0x{ftype:04x})")

    sp_off = fhdr
    sp_type, sp_hdr, sp_size, str_count, style_count, flags, str_start, style_start = (
        struct.unpack_from("<HHIIIIII", data, sp_off)
    )
    if sp_type != RES_STRING_POOL_TYPE:
        raise ValueError(f"Expected string pool at offset {sp_off}, got 0x{sp_type:04x}")
    if style_count != 0 or style_start != 0:
        raise ValueError("Styled string pools are not supported")

    is_utf8 = bool(flags & UTF8_FLAG)
    offsets = list(struct.unpack_from(f"<{str_count}I", data, sp_off + sp_hdr))
    strings_base = sp_off + str_start
    strings = [
        _read_u8_str(data, strings_base + o) if is_utf8 else _read_u16_str(data, strings_base + o)
        for o in offsets
    ]

    if perm in strings:
        print(f"axml_add_perm: {perm} already present")
        return data

    # Append permission string to pool
    perm_idx = len(strings)
    raw_strings = bytearray(data[strings_base : sp_off + sp_size])
    new_str_off = len(raw_strings)
    raw_strings += _encode_u8_str(perm) if is_utf8 else _encode_u16_str(perm)
    while len(raw_strings) % 4 != 0:
        raw_strings += b"\x00"

    offsets.append(new_str_off)
    new_str_start = sp_hdr + 4 * len(offsets)
    new_sp_size = new_str_start + len(raw_strings)
    new_sp = (
        struct.pack(
            "<HHIIIIII",
            sp_type,
            sp_hdr,
            new_sp_size,
            len(offsets),
            0,
            flags,
            new_str_start,
            0,
        )
        + struct.pack(f"<{len(offsets)}I", *offsets)
        + bytes(raw_strings)
    )

    strings.append(perm)
    android_ns = strings.index("http://schemas.android.com/apk/res/android")
    uses_perm_idx = strings.index("uses-permission")
    name_idx = strings.index("name")

    # Find end of <manifest> START_ELEMENT chunk
    rest = data[sp_off + sp_size :]
    pos = 0
    insert_at = None
    while pos < len(rest):
        ctype, chdr, csize = struct.unpack_from("<HHI", rest, pos)
        if ctype == RES_XML_START_ELEMENT_TYPE:
            _, name_sidx = struct.unpack_from("<II", rest, pos + 16)
            if strings[name_sidx] == "manifest":
                insert_at = pos + csize
                break
        pos += csize

    if insert_at is None:
        raise ValueError("Could not find <manifest> START_ELEMENT")

    # Build <uses-permission android:name="<perm>"/> START_ELEMENT + END_ELEMENT
    # ResXMLTree_attrExt (20 bytes) + 1 attribute (20 bytes)
    start_hdr = struct.pack("<HHIII", RES_XML_START_ELEMENT_TYPE, 16, 56, 0, 0xFFFFFFFF)
    start_ext = struct.pack("<IIHHHHHH", 0xFFFFFFFF, uses_perm_idx, 20, 20, 1, 0, 0, 0)
    attr = struct.pack("<IIIHBBI", android_ns, name_idx, perm_idx, 8, 0, TYPE_STRING, perm_idx)
    end_elem = struct.pack("<HHIIIII", RES_XML_END_ELEMENT_TYPE, 16, 24, 0, 0xFFFFFFFF, 0xFFFFFFFF, uses_perm_idx)
    injected = start_hdr + start_ext + attr + end_elem

    new_rest = rest[:insert_at] + injected + rest[insert_at:]
    new_fsize = fhdr + len(new_sp) + len(new_rest)
    return struct.pack("<HHI", ftype, fhdr, new_fsize) + new_sp + new_rest


if __name__ == "__main__":
    if len(sys.argv) != 4:
        print("usage: axml_add_perm.py <in.xml> <out.xml> <permission>", file=sys.stderr)
        sys.exit(2)
    with open(sys.argv[1], "rb") as f:
        inp = f.read()
    out = inject_permission(inp, sys.argv[3])
    with open(sys.argv[2], "wb") as f:
        f.write(out)
    print(f"axml_add_perm: injected {sys.argv[3]} ({len(inp)} -> {len(out)} bytes)")
