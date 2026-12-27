"""Firma un APK (esquema v2). Uso: CLAVE=... python3 firma/firmar.py entrada.apk salida.apk"""
import hashlib, os, struct, sys
from cryptography.hazmat.primitives import hashes, serialization as ser
from cryptography.hazmat.primitives.asymmetric import padding
from cryptography.hazmat.primitives.serialization import pkcs12

u32 = lambda n: struct.pack('<I', n)
u64 = lambda n: struct.pack('<Q', n)
lp = lambda b: u32(len(b)) + b
ALGO = 0x0103  # RSA PKCS#1 v1.5 con SHA-256

def firma(d, clave, aqui=os.path.dirname(os.path.abspath(__file__))):
    k, cert, _ = pkcs12.load_key_and_certificates(open(aqui + '/botin.p12', 'rb').read(), clave.encode())
    e = d.rfind(b'PK\x05\x06')
    assert e >= 0 and len(d) == e + 22, 'ZIP con comentario o dañado'
    tam, cd = struct.unpack('<II', d[e + 12:e + 20])
    assert cd + tam == e, 'ZIP inesperado'
    assert d[cd - 16:cd] != b'APK Sig Block 42', 'Ya está firmado'
    trozos = [s[i:i + 2**20] for s in (d[:cd], d[cd:e], d[e:]) for i in range(0, len(s), 2**20)]
    dig = hashlib.sha256(b'\x5a' + u32(len(trozos)) + b''.join(hashlib.sha256(b'\xa5' + u32(len(t)) + t).digest() for t in trozos)).digest()
    datos = lp(lp(u32(ALGO) + lp(dig))) + lp(lp(cert.public_bytes(ser.Encoding.DER))) + lp(b'')
    sig = k.sign(datos, padding.PKCS1v15(), hashes.SHA256())
    pub = k.public_key().public_bytes(ser.Encoding.DER, ser.PublicFormat.SubjectPublicKeyInfo)
    firmante = lp(datos) + lp(lp(u32(ALGO) + lp(sig))) + lp(pub)
    v = u32(0x7109871A) + lp(lp(firmante))
    par = u64(len(v)) + v
    n = len(par) + 24
    bloque = u64(n) + par + u64(n) + b'APK Sig Block 42'
    return d[:cd] + bloque + d[cd:e] + d[e:e + 16] + u32(cd + len(bloque)) + d[e + 20:]

if __name__ == '__main__':
    open(sys.argv[2], 'wb').write(firma(open(sys.argv[1], 'rb').read(), os.environ['CLAVE']))
    print('Firmado:', sys.argv[2])
