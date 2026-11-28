# Writes compose-raven-foundation's PdfFixtures.kt: python3 tools/pdf-fixtures.py <path of PdfFixtures.kt>.
# two small PDF documents for PdfViewTest, the second encrypted (RC4 40-bit,
# the standard security handler's revision 2) with the user password "secret".
import hashlib, base64, sys
PAD = bytes.fromhex('28BF4E5E4E758A4164004E56FFFA01082E2E00B6D0683E802F0CA9FE6453697A')
def rc4(key, data):
    S = list(range(256)); j = 0
    for i in range(256):
        j = (j + S[i] + key[i % len(key)]) % 256; S[i], S[j] = S[j], S[i]
    out = bytearray(); i = j = 0
    for b in data:
        i = (i + 1) % 256; j = (j + S[i]) % 256; S[i], S[j] = S[j], S[i]
        out.append(b ^ S[(S[i] + S[j]) % 256])
    return bytes(out)
def pad(pw): return (pw.encode() + PAD)[:32]

def make(pages, title, password=None):
    file_id = hashlib.md5(title.encode()).digest()
    key = None
    if password is not None:
        P = -4
        o = rc4(hashlib.md5(pad('owner')).digest()[:5], pad(password))
        key = hashlib.md5(pad(password) + o + (P & 0xffffffff).to_bytes(4, 'little') + file_id).digest()[:5]
        u = rc4(key, PAD)
    def objkey(n): return hashlib.md5(key + n.to_bytes(3, 'little') + (0).to_bytes(2, 'little')).digest()[:10]
    def enc(n, data): return rc4(objkey(n), data) if key else data
    objects = {}
    kids = ' '.join('%d 0 R' % (3 + 2 * i) for i in range(len(pages)))
    objects[1] = b'<< /Type /Catalog /Pages 2 0 R >>'
    objects[2] = ('<< /Type /Pages /Kids [%s] /Count %d >>' % (kids, len(pages))).encode()
    font = 3 + 2 * len(pages)
    for i, (w, h, text) in enumerate(pages):
        n = 3 + 2 * i
        objects[n] = ('<< /Type /Page /Parent 2 0 R /MediaBox [0 0 %d %d] /Contents %d 0 R /Resources << /Font << /F1 %d 0 R >> >> >>' % (w, h, n + 1, font)).encode()
        stream = enc(n + 1, ('BT /F1 18 Tf 20 %d Td (%s) Tj ET' % (h // 2, text)).encode())
        objects[n + 1] = b'<< /Length %d >>\nstream\n' % len(stream) + stream + b'\nendstream'
    objects[font] = b'<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>'
    info = font + 1
    objects[info] = b'<< /Title <' + enc(info, title.encode()).hex().encode() + b'> >>'
    count = info
    if key:
        count = info + 1
        objects[count] = b'<< /Filter /Standard /V 1 /R 2 /O <' + o.hex().encode() + b'> /U <' + u.hex().encode() + b'> /P -4 >>'
    out = bytearray(b'%PDF-1.4\n'); offsets = {}
    for n in range(1, count + 1):
        offsets[n] = len(out)
        out += b'%d 0 obj\n' % n + objects[n] + b'\nendobj\n'
    xref = len(out)
    out += b'xref\n0 %d\n0000000000 65535 f \n' % (count + 1)
    for n in range(1, count + 1): out += b'%010d 00000 n \n' % offsets[n]
    trailer = '<< /Size %d /Root 1 0 R /Info %d 0 R /ID [<%s><%s>]%s >>' % (count + 1, info, file_id.hex(), file_id.hex(), (' /Encrypt %d 0 R' % count) if key else '')
    out += b'trailer\n' + trailer.encode() + b'\nstartxref\n%d\n%%%%EOF\n' % xref
    return bytes(out)

plain = make([(200, 100, 'Hello Raven'), (300, 400, 'Second page'), (300, 400, 'Third page')], 'Test document')
locked = make([(200, 200, 'Locked page'), (200, 200, 'Locked too')], 'Locked document', password='secret')
def kt(name, data, doc):
    b64 = base64.b64encode(data).decode()
    chunks = [b64[i:i + 96] for i in range(0, len(b64), 96)]
    return '/** %s */\ninternal val %s: ByteArray = Base64.decode(\n%s,\n)\n' % (doc, name, '\n'.join('    "%s" +' % c for c in chunks)[:-2])
src = '''@file:OptIn(ExperimentalEncodingApi::class)

package raven.compose.foundation

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

// Two small PDF documents for PdfViewTest, written by compose/tools/pdf-fixtures.py (do not edit;
// run it again): the second is encrypted with the standard security handler
// (RC4 40-bit, revision 2), its user password "secret".

''' + kt('PlainPdf', plain, 'Three pages, 200 x 100 then 300 x 400 points twice, "Test document", with a line of text each.') + '\n' + kt('LockedPdf', locked, 'Two pages of 200 x 200 points, "Locked document", opened with the password "secret".')
open(sys.argv[1], 'w').write(src)
print(len(plain), len(locked))
