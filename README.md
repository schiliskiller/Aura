# Aura

**Lenguaje accesible para criptografía en español** · *An accessible cryptography language in Spanish*

[Español](#español) · [English](#english)

![Arquitectura de Aura](arquitectura.png)

---

## Español

### ¿Qué es Aura?

Aura es un lenguaje de dominio específico para hacer operaciones criptográficas: cifrar, descifrar, codificar, crear huellas (hashes) y hacer ataques de fuerza bruta. Está pensado para **personas ciegas o con baja visión** que programan con lector de pantalla (NVDA, JAWS, Orca) o con línea Braille.

En los lenguajes de programación comunes el código depende de llaves, corchetes, paréntesis y punto y coma. Escuchado con un lector de pantalla, ese código es lento, monótono y confuso. Aura lo evita de esta forma:

- **Palabras en español**, cada una con una forma corta: `cifrar` o `cif`, `imprimir` o `impr`.
- **Cada instrucción termina con un salto de línea** (Enter), sin `;` ni llaves.
- **Los mensajes de error están en texto plano** e indican línea y columna, para que se lean bien en voz alta y en Braille.
- **No distingue mayúsculas de minúsculas**: `CIFRAR`, `Cifrar` y `cifrar` funcionan igual.
- **Muestra todos los errores en una sola pasada**, no solo el primero.

### ¿Para qué sirve?

- **Accesibilidad:** reduce la brecha tecnológica para que las personas con discapacidad visual puedan aprender y usar criptografía.
- **Educación:** enseña criptografía a estudiantes que apenas empiezan, sin necesidad de conocer librerías externas.
- **Retos CTF:** resuelve la parte mecánica de las competencias *Capture The Flag*, como decodificar Base64 o probar las claves de César.
- **Uso diario:** protege textos y archivos con algoritmos clásicos y modernos.

### Operaciones y algoritmos

| Operación | Forma completa | Forma corta | Algoritmos |
|---|---|---|---|
| Cifrar | `cifrar` | `cif` | `aes128`, `aes256`, `chacha20`, `cesar`, `vigenere`, `xor` |
| Descifrar | `descifrar` | `dcif` | los mismos que cifrar |
| Codificar | `codificar` | `cod` | `base64` |
| Decodificar | `decodificar` | `dcod` | `base64` |
| Huella (hash) | `huella` | `h` | `sha256`, `sha512`, `sha3` |
| Identificar | `identificar` | `ident` | detecta el tipo de dato |
| Fuerza bruta | `probar cesar` | — | prueba los 25 desplazamientos |
| Imprimir | `imprimir` | `impr` | — |
| Guardar | `guardar ... en archivo` | `guar ... en arch` | — |

Aura usa solo **cifrado simétrico**: la misma clave cifra y descifra.

### Ejemplo

```
; cifrar y descifrar un mensaje
cifrar chacha20
texto 'buenosdias'
clave 'clavesin'
resultado secreto
fin cif

dcif chacha20
c secreto
k 'clavesin'
m recuperado
fin dcif

imprimir recuperado
.
```

Las formas cortas siguen la fórmula de cifrado `C = E(M, K)`: `m` es el mensaje, `k` la clave y `c` el texto cifrado. Todo programa termina con un punto (`.`) en la última línea.

### Requisitos

- Java 11 o más reciente (JDK, porque se necesita `javac`)
- JavaCC 7
- Un editor de texto cualquiera

### Instalación y uso

```bash
cd src
javacc Grammar.jj        # genera el analizador
javac *.java             # compila
java AuraParser ../test/primer.aura
```

Si no indicas un archivo, `java AuraParser` abre una ventana para elegirlo. Acepta archivos `.aura` y `.txt`.

Al ejecutar un programa, Aura hace tres fases:

1. **Análisis léxico:** muestra los tokens reconocidos, con su línea y columna.
2. **Análisis sintáctico:** revisa el orden de las instrucciones y se recupera de los errores en modo pánico.
3. **Ejecución:** hace las operaciones. Solo se ejecuta si no hubo errores léxicos ni sintácticos.

Ejemplo de mensaje de error:

```
Error 1: Error lexico en linea 6, columna 1: no se esperaba caracter no valido '@'
Analisis terminado con 1 error(es): 1 lexico(s) y 0 sintactico(s)
```

### Estructura del proyecto

```
Aura/
├── src/
│   ├── Grammar.jj     # gramática: tokens, reglas y manejo de errores (JavaCC)
│   └── Cripto.java    # motor que ejecuta las operaciones criptográficas
├── test/              # programas de prueba (.aura)
└── arquitectura.png   # diagrama de la arquitectura
```

### Información académica

Proyecto final de la materia **Lenguajes Formales y Compiladores**, del programa educativo Ingeniería Informática de la **Universidad Veracruzana**, 2026.

El proyecto aplica los temas del curso: análisis léxico (expresiones regulares y autómatas), gramáticas libres de contexto, análisis sintáctico descendente LL(1) con JavaCC, árboles de derivación y recuperación de errores en modo pánico.

### Autores

- Martha Denisse Lara Xocuis
- Alan Martínez Schleske

---

## English

### What is Aura?

Aura is a domain-specific language for cryptographic operations: encryption, decryption, encoding, hashing and brute-force attacks. It is designed for **blind and low-vision programmers** who use a screen reader (NVDA, JAWS, Orca) or a Braille display.

In most programming languages, code depends on braces, brackets, parentheses and semicolons. Read aloud by a screen reader, that code is slow, monotonous and confusing. Aura avoids this:

- **Spanish keywords**, each with a short form: `cifrar` or `cif` (encrypt), `imprimir` or `impr` (print).
- **Every statement ends with a line break** (Enter), with no `;` or braces.
- **Error messages are plain text** and give the line and column, so they read well aloud and in Braille.
- **Case-insensitive**: `CIFRAR`, `Cifrar` and `cifrar` all work the same.
- **All errors are reported in a single pass**, not just the first one.

### What is it for?

- **Accessibility:** closes the technology gap so visually impaired people can learn and use cryptography.
- **Education:** teaches cryptography to beginners without requiring external libraries.
- **CTF challenges:** handles the mechanical parts of *Capture The Flag* competitions, such as decoding Base64 or trying every Caesar key.
- **Everyday use:** protects text and files with classic and modern algorithms.

### Operations and algorithms

| Operation | Full form | Short form | Algorithms |
|---|---|---|---|
| Encrypt | `cifrar` | `cif` | `aes128`, `aes256`, `chacha20`, `cesar`, `vigenere`, `xor` |
| Decrypt | `descifrar` | `dcif` | same as encrypt |
| Encode | `codificar` | `cod` | `base64` |
| Decode | `decodificar` | `dcod` | `base64` |
| Hash | `huella` | `h` | `sha256`, `sha512`, `sha3` |
| Identify | `identificar` | `ident` | guesses the data type |
| Brute force | `probar cesar` | — | tries all 25 shifts |
| Print | `imprimir` | `impr` | — |
| Save | `guardar ... en archivo` | `guar ... en arch` | — |

Aura only supports **symmetric encryption**: the same key encrypts and decrypts.

### Example

```
; encode a message and print it
cod base64
m 'hello world'
c encoded
fin cod

impr encoded
.
```

The short forms follow the encryption formula `C = E(M, K)`: `m` is the message, `k` the key and `c` the ciphertext. Every program ends with a period (`.`) on its last line.

### Requirements

- Java 11 or later (a JDK, because `javac` is needed)
- JavaCC 7
- Any text editor

### Build and run

```bash
cd src
javacc Grammar.jj        # generates the parser
javac *.java             # compiles
java AuraParser ../test/primer.aura
```

If no file is given, `java AuraParser` opens a file chooser. It accepts `.aura` and `.txt` files.

Running a program goes through three phases:

1. **Lexical analysis:** lists the recognized tokens with their line and column.
2. **Syntax analysis:** checks the order of the statements and recovers from errors in panic mode.
3. **Execution:** runs the operations, only if there were no lexical or syntax errors.

### Project structure

```
Aura/
├── src/
│   ├── Grammar.jj     # grammar: tokens, rules and error handling (JavaCC)
│   └── Cripto.java    # engine that runs the cryptographic operations
├── test/              # sample programs (.aura)
└── arquitectura.png   # architecture diagram
```

### Academic information

Final project for the course **Formal Languages and Compilers** (*Lenguajes Formales y Compiladores*), Computer Engineering program (*Ingeniería Informática*), **Universidad Veracruzana**, 2026.

The project applies the course topics: lexical analysis (regular expressions and automata), context-free grammars, LL(1) top-down parsing with JavaCC, derivation trees and panic-mode error recovery.

### Authors

- Martha Denisse Lara Xocuis
- Alan Martínez Schleske
