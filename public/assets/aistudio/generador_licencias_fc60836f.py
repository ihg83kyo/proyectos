import hashlib

# ⚠️ CAMBIA ESTA FRASE SECRETA POR UNA TUYA Y NO LA COMPARTAS CON NADIE
SECRET_SALT = "H-SERVIAUTOZ-PITWALL-2026-CLAVE-MAESTRA"

def generar_llave(codigo_equipo):
    codigo_limpio = codigo_equipo.strip().upper().replace("-", "")
    raw = f"{codigo_limpio}:{SECRET_SALT}".encode("utf-8")
    hash_hex = hashlib.sha256(raw).hexdigest().upper()
    # Formato XXXX-XXXX-XXXX-XXXX
    return f"{hash_hex[:4]}-{hash_hex[4:8]}-{hash_hex[8:12]}-{hash_hex[12:16]}"

if __name__ == "__main__":
    print("=== GENERADOR DE LICENCIAS PIT WALL OS ===")
    while True:
        code = input("\nIngresa el Código de Equipo del cliente (o 'salir'): ")
        if code.lower() == 'salir':
            break
        llave = generar_llave(code)
        print(f"👉 Llave de Activación para enviar al cliente:  {llave}")