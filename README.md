# Aura

**Lenguaje accesible para criptografía en español** · *An accessible cryptography language in Spanish*

[Español](#español) · [English](#english)

![Arquitectura de Aura](arquitectura.png)

---

## Español

### ¿Qué es Aura?

Aura es un lenguaje de dominio específico para hacer operaciones criptográficas: cifrar, descifrar, codificar, crear huellas (hashes) y hacer ataques de fuerza bruta. Está pensado para **personas ciegas o con baja visión** que programan con lector de pantalla (NVDA, JAWS, Orca) o con línea Braille.

En los lenguajes de programación comunes el código depende de llaves, corchetes, paréntesis y punto y coma. Escuchado con un lector de pantalla, ese código es lento, monótono y confuso. Aura lo evita de esta forma:

- **Palabras en español**, la mayoría con una forma corta: `cifrar` o `cif`, `imprimir` o `impr`.
- **Cada instrucción termina con un salto de línea** (Enter), sin `;` ni llaves.
- **Los mensajes están en texto plano**, sin símbolos decorativos, e indican línea y columna, para que se lean bien en voz alta y en Braille.
- **No distingue mayúsculas de minúsculas** en las palabras reservadas: `CIFRAR`, `Cifrar` y `cifrar` funcionan igual.
- **Muestra todos los errores en una sola pasada**, no solo el primero, y dice qué se esperaba en ese lugar.
- **Incluye un menú por terminal** con opciones numeradas, para no tener que escribir el nombre del archivo cada vez.

### ¿Para qué sirve?

- **Accesibilidad:** reduce la brecha tecnológica para que las personas con discapacidad visual puedan aprender y usar criptografía.
- **Educación:** enseña criptografía a estudiantes que apenas empiezan, sin necesidad de conocer librerías externas.
- **Retos CTF:** resuelve la parte mecánica de las competencias *Capture The Flag*, como decodificar Base64 o probar las claves de César.
- **Uso diario:** protege textos con algoritmos clásicos y modernos y guarda los resultados en archivos.

### Operaciones y algoritmos

| Operación | Forma completa | Forma corta | Algoritmos |
|---|---|---|---|
| Cifrar | `cifrar` | `cif` | `aes128`, `aes256`, `chacha20`, `cesar`, `vigenere`, `xor` |
| Descifrar | `descifrar` | `dcif` | los mismos que cifrar |
| Codificar | `codificar` | `cod` | `base64` |
| Decodificar | `decodificar` | `dcod` | `base64` |
| Huella (hash) | `huella` | `h` | `sha256`, `sha512`, `sha3` (SHA3-256) |
| Identificar | `identificar` | `ident` | reconoce huellas MD5, SHA-1, SHA-256, SHA3-256 y SHA-512, y datos en Base64 |
| Fuerza bruta | `probar cesar` | — | prueba los 25 desplazamientos |
| Imprimir | `imprimir` | `impr` | — |
| Guardar | `guardar ... en archivo` | `guar ... en arch` | — |

Campos de los bloques:

| Campo | Forma corta | Contenido |
|---|---|---|
| `texto` | `m` al cifrar, codificar o crear una huella; `c` al descifrar o decodificar | el texto de entrada |
| `clave` | `k` | la clave (solo en cifrar y descifrar) |
| `resultado` | `c` al cifrar, codificar o crear una huella; `m` al descifrar o decodificar | la variable donde se guarda el resultado |

Las formas cortas siguen la fórmula de cifrado `C = E(M, K)`: `m` es el mensaje, `k` la clave y `c` el texto cifrado. César usa una clave numérica (`k 3`) y Vigenère una palabra (`k 'limon'`). Aura usa solo **cifrado simétrico**: la misma clave cifra y descifra.

AES y ChaCha20 usan cifrado autenticado (`AES/GCM/NoPadding` y `ChaCha20-Poly1305`) con claves derivadas con PBKDF2 y sal e IV aleatorios, así que cifrar dos veces el mismo texto da resultados distintos. Todo se hace con las librerías nativas de Java (`javax.crypto` y `java.security`).

### Ejemplo

```
; cifrar y descifrar un mensaje
cifrar chacha20
texto 'buenosdias'
clave 'clavesin'
resultado secreto
fin cifrar

dcif chacha20
c secreto
k 'clavesin'
m recuperado
fin dcif

imprimir recuperado
.
```

Todo programa termina con un punto (`.`) en la última línea. Después de `fin` se puede repetir el nombre del bloque (`fin cifrar` o `fin cif`) o no; se recomienda para saber qué bloque se está cerrando. Los comentarios empiezan con `;`.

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

En Windows, si JavaCC está en `C:\javacc`, el primer comando es `java -cp C:\javacc\javacc-7.0.13.jar javacc Grammar.jj`.

Formas de ejecutar Aura:

| Comando | Qué hace |
|---|---|
| `java AuraParser programa.aura` | Analiza y ejecuta el archivo indicado. |
| `java AuraParser` | Abre una ventana para elegir el archivo (solo `.aura` o `.txt`). |
| `java AuraParser -menu` | Abre el menú por terminal. También acepta un archivo: `java AuraParser -menu programa.aura`. |
| `java AuraParser programa.aura -matriz` | Además, muestra la gramática en BNF, los conjuntos FIRST y FOLLOW y la matriz predictiva LL(1), y guarda `matriz_predictiva.csv` y `first_follow.csv` en la carpeta del programa. |
| `java AuraParser programa.aura -traza` | Además, muestra paso por paso el análisis LL(1) del programa con una pila. |

Las opciones pueden ir antes o después del nombre del archivo y se pueden combinar (`-matriz -traza`).

El menú tiene estas opciones: elegir el archivo escribiendo su ruta o con una ventana, analizar y ejecutar, ver la matriz predictiva, ver la traza, ver las dos, ver el programa con el número de cada línea y salir.

### ¿Qué muestra Aura al ejecutar?

1. **Análisis léxico:** la lista de tokens reconocidos, con su línea y columna.
2. **Análisis sintáctico:** revisa el orden de las instrucciones y se recupera de los errores en modo pánico. Al terminar muestra:
   - el **árbol sintáctico** en el formato del comando `tree` (solo si no hay errores),
   - la **tabla de símbolos**, con el tipo de cada variable y las líneas donde se declara y se usa,
   - la **tabla de errores**, con el código, el tipo, la línea, la columna y el lexema de cada error.
3. **Ejecución:** hace las operaciones. Solo ocurre si no hubo errores léxicos ni sintácticos, y se detiene en el primer error de ejecución (por ejemplo, una clave incorrecta al descifrar).

Fragmento del árbol sintáctico:

```
Init
├── Sentencia
│   └── ComandoImprimir
│       ├── IMPR (imprimir)
│       ├── Valor
│       │   └── ID recuperado
│       └── Saltos
│           └── NEWL
├── PUNTO (.)
├── NEWL
└── EOF
```

Tabla de símbolos de `test/prueba_tabla_simbolos.aura`, que cifra, descifra, saca una huella, imprime dos variables y guarda una:

```
Tabla de simbolos:
Nombre     | Tipo                        | Alcance | Declarada en linea | Usada en linea(s)
-----------+-----------------------------+---------+--------------------+------------------
secreto    | texto cifrado (chacha20)    | global  | 5                  | 9, 21
recuperado | texto descifrado (chacha20) | global  | 11                 | 15, 19
huellita   | huella (sha256)             | global  | 16                 | 20
Total: 3 simbolo(s)
```

Si una variable se usa sin haberse declarado, su tipo es `desconocido` y su línea de declaración dice `no declarada`; si se declara y nunca se usa, dice `sin usos`.

En Windows, si las líneas del árbol aparecen como signos de interrogación, escribe `chcp 65001` en la terminal antes de ejecutar Aura.

### Manejo de errores

Para `test/error1.aura`, Aura muestra cada error en cuanto lo detecta:

```
Error 1: Error lexico en linea 6, columna 1: no se esperaba caracter no valido '@'
Error 2: Error sintactico en linea 9, columna 1: no se esperaba '5'
    Se esperaba: cifrar (cif), descifrar (dcif), codificar (cod), decodificar (dcod), probar, huella (h), identificar (ident), guardar (guar) o imprimir (impr).
Error 3: Error lexico en linea 10, columna 1: no se esperaba caracter no valido '#'
...
Error 7: Error lexico en linea 14, columna 1: no se esperaba caracter no valido '~'
```

Al terminar el análisis imprime la tabla de errores, ordenada por línea, con el total por tipo:

```
Tabla de errores:
Codigo | Tipo       | Linea | Columna | Lexema | Descripcion
-------+------------+-------+---------+--------+----------------------------------------
LEX-01 | lexico     | 6     | 1       | @      | caracter no valido
SIN-01 | sintactico | 9     | 1       | 5      | la linea no empieza con una instruccion
LEX-01 | lexico     | 10    | 1       | #      | caracter no valido
LEX-01 | lexico     | 11    | 1       | *      | caracter no valido
LEX-01 | lexico     | 12    | 1       | `      | caracter no valido
LEX-01 | lexico     | 13    | 1       | ^      | caracter no valido
LEX-01 | lexico     | 14    | 1       | ~      | caracter no valido
Total: 7 error(es): 6 lexico(s) y 1 sintactico(s)
Se omitieron 1 error(es) en cascada, que eran consecuencia de un error anterior en un bloque.

Analisis terminado con 7 error(es): 6 lexico(s) y 1 sintactico(s)

El programa no se ejecuto porque tiene errores.
```

- **Códigos de error:** `LEX-01` a `LEX-04` para errores léxicos (carácter no válido, comilla sin cerrar, comillas dobles, acento o ñ fuera de comillas) y `SIN-01` a `SIN-10` para errores sintácticos.
- **Lo que se esperaba:** debajo de casi todos los errores sintácticos aparece la lista de lo que podía ir en ese lugar; los errores de comillas y acentos dan una sugerencia.
- **Errores en cascada:** si un error ocurre dentro de un bloque, las líneas siguientes de ese bloque no se reportan como errores nuevos; al final se indica cuántos se omitieron.
- **Límite:** se muestran como máximo 50 errores.

### Estructura del repositorio

```
Aura/
├── README.md
├── arquitectura.png                  diagrama de la arquitectura
├── src/                              versión final del compilador
│   ├── Grammar.jj                    tokens, gramática, manejo de errores, árbol,
│   │                                 tabla de símbolos, tabla de errores, menú y main
│   ├── Cripto.java                   motor de ejecución y algoritmos criptográficos
│   └── MatrizPredictiva.java         FIRST, FOLLOW, matriz predictiva LL(1) y traza
├── AnalizadorLexico/
│   └── Grammar.jj                    entrega de la etapa de análisis léxico y sintáctico
│                                     (reconoce y reporta errores, sin ejecutar)
├── AnalizadorSemantico/              entrega de la etapa final (mismos archivos que src/)
│   ├── Grammar.jj
│   ├── Cripto.java
│   └── MatrizPredictiva.java
├── docs/
│   ├── AURA_ManualTecnico.pdf        manual técnico
│   └── AURA_ManualUsuario.pdf        manual de usuario
└── test/                             programas de prueba
    ├── primer.aura, prueba*.aura, cesar.aura, punto.aura    programas correctos
    ├── ejemplo1_cifrado_aes.aura ... ejemplo5_errores.aura  ejemplos del manual técnico
    ├── prueba_tabla_simbolos.aura    tabla de símbolos con varias variables
    ├── prueba_traza.aura             programa corto para la opción -traza
    ├── prueba_ambiguedad.aura        cierre opcional después de 'fin'
    ├── prueba_reto.aura              reto CTF: Base64 y fuerza bruta de César
    ├── error1.aura, error2.aura, error3.aura                errores léxicos y sintácticos
    ├── error_ejecucion.aura, errores_ejecucion.aura         errores de ejecución
    └── vacio.aura                    archivo vacío
```

Los archivos que genera JavaCC (`AuraParser.java`, `Token.java`, etc.), los `.class` y los archivos que crean los programas de prueba están en `.gitignore`. Cualquier cambio se hace en `Grammar.jj` y se vuelve a ejecutar `javacc Grammar.jj`.

### Documentación

- **Manual de usuario** (`docs/AURA_ManualUsuario.pdf`): instalación, primer programa, todas las operaciones, un reto CTF resuelto paso a paso y cómo corregir los errores más comunes.
- **Manual técnico** (`docs/AURA_ManualTecnico.pdf`): requerimientos, tokens y expresiones regulares, gramática en BNF y en Forma Normal de Chomsky, derivaciones, diagramas de sintaxis, árboles de derivación, ambigüedad, conjuntos FIRST y FOLLOW, matriz predictiva LL(1), manejo de errores, diseño interno y ejemplos completos.

### Limitaciones

- Solo cifrado simétrico; no hay RSA ni firmas digitales.
- No tiene análisis semántico: una variable que no existe o una clave de César que no es número se detectan al ejecutar (la tabla de símbolos ayuda a encontrarlas antes).
- No tiene condicionales, ciclos ni funciones.
- Fuera de las comillas no se aceptan acentos ni ñ.
- `probar` solo funciona con César.

### Información académica

Proyecto final de la materia **Lenguajes Formales y Compiladores**, del programa educativo Ingeniería Informática de la **Universidad Veracruzana**, 2026.

El proyecto aplica los temas del curso: análisis léxico (expresiones regulares y autómatas), gramáticas libres de contexto, forma BNF y Forma Normal de Chomsky, derivaciones y árboles de derivación, ambigüedad, análisis sintáctico descendente LL(1) con conjuntos FIRST y FOLLOW y matriz predictiva, generadores de analizadores (JavaCC), tabla de símbolos y recuperación de errores en modo pánico.

### Autores

- Martha Denisse Lara Xocuis
- Alan Martínez Schleske

---

## English

### What is Aura?

Aura is a domain-specific language for cryptographic operations: encryption, decryption, encoding, hashing and brute-force attacks. It is designed for **blind and low-vision programmers** who use a screen reader (NVDA, JAWS, Orca) or a Braille display.

In most programming languages, code depends on braces, brackets, parentheses and semicolons. Read aloud by a screen reader, that code is slow, monotonous and confusing. Aura avoids this:

- **Spanish keywords**, most with a short form: `cifrar` or `cif` (encrypt), `imprimir` or `impr` (print).
- **Every statement ends with a line break** (Enter), with no `;` or braces.
- **Messages are plain text**, with no decorative symbols, and give the line and column, so they read well aloud and in Braille.
- **Keywords are case-insensitive**: `CIFRAR`, `Cifrar` and `cifrar` all work the same.
- **All errors are reported in a single pass**, not just the first one, with what was expected at that point.
- **A terminal menu** with numbered options, so the file name does not have to be typed every time.

### What is it for?

- **Accessibility:** closes the technology gap so visually impaired people can learn and use cryptography.
- **Education:** teaches cryptography to beginners without requiring external libraries.
- **CTF challenges:** handles the mechanical parts of *Capture The Flag* competitions, such as decoding Base64 or trying every Caesar key.
- **Everyday use:** protects text with classic and modern algorithms and saves the results to files.

### Operations and algorithms

| Operation | Full form | Short form | Algorithms |
|---|---|---|---|
| Encrypt | `cifrar` | `cif` | `aes128`, `aes256`, `chacha20`, `cesar`, `vigenere`, `xor` |
| Decrypt | `descifrar` | `dcif` | same as encrypt |
| Encode | `codificar` | `cod` | `base64` |
| Decode | `decodificar` | `dcod` | `base64` |
| Hash | `huella` | `h` | `sha256`, `sha512`, `sha3` (SHA3-256) |
| Identify | `identificar` | `ident` | recognizes MD5, SHA-1, SHA-256, SHA3-256 and SHA-512 hashes, and Base64 data |
| Brute force | `probar cesar` | — | tries all 25 shifts |
| Print | `imprimir` | `impr` | — |
| Save | `guardar ... en archivo` | `guar ... en arch` | — |

Block fields:

| Field | Short form | Content |
|---|---|---|
| `texto` | `m` to encrypt, encode or hash; `c` to decrypt or decode | the input text |
| `clave` | `k` | the key (encrypt and decrypt only) |
| `resultado` | `c` to encrypt, encode or hash; `m` to decrypt or decode | the variable that stores the result |

The short forms follow the encryption formula `C = E(M, K)`: `m` is the message, `k` the key and `c` the ciphertext. Caesar takes a numeric key (`k 3`) and Vigenère a word (`k 'limon'`). Aura only supports **symmetric encryption**: the same key encrypts and decrypts.

AES and ChaCha20 use authenticated encryption (`AES/GCM/NoPadding` and `ChaCha20-Poly1305`) with PBKDF2-derived keys and random salt and IV, so encrypting the same text twice gives different results. Everything uses Java's built-in libraries (`javax.crypto` and `java.security`).

### Example

```
; encrypt and decrypt a message
cifrar chacha20
texto 'buenosdias'
clave 'clavesin'
resultado secreto
fin cifrar

dcif chacha20
c secreto
k 'clavesin'
m recuperado
fin dcif

imprimir recuperado
.
```

Every program ends with a period (`.`) on its last line. After `fin`, repeating the block name (`fin cifrar` or `fin cif`) is optional but recommended, to know which block is being closed. Comments start with `;`.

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

On Windows, with JavaCC in `C:\javacc`, the first command is `java -cp C:\javacc\javacc-7.0.13.jar javacc Grammar.jj`.

Ways to run Aura:

| Command | What it does |
|---|---|
| `java AuraParser program.aura` | Analyzes and runs the given file. |
| `java AuraParser` | Opens a file chooser (`.aura` or `.txt` only). |
| `java AuraParser -menu` | Opens the terminal menu. It also accepts a file: `java AuraParser -menu program.aura`. |
| `java AuraParser program.aura -matriz` | Also prints the BNF grammar, the FIRST and FOLLOW sets and the LL(1) predictive table, and saves `matriz_predictiva.csv` and `first_follow.csv` next to the program. |
| `java AuraParser program.aura -traza` | Also prints a step-by-step LL(1) stack trace of the program. |

Options can go before or after the file name and can be combined (`-matriz -traza`).

The menu lets you choose the file by typing its path or with a file chooser, analyze and run it, view the predictive table, the trace or both, list the program with line numbers, and exit.

### What does Aura print?

1. **Lexical analysis:** the recognized tokens with their line and column.
2. **Syntax analysis:** checks the order of the statements and recovers from errors in panic mode. Then it prints:
   - the **syntax tree** in the format of the `tree` command (only if there are no errors),
   - the **symbol table**, with the type of each variable and the lines where it is declared and used,
   - the **error table**, with the code, type, line, column and lexeme of each error.
3. **Execution:** runs the operations, only if there were no lexical or syntax errors, and stops at the first runtime error (for example, a wrong decryption key).

Part of a syntax tree:

```
Init
├── Sentencia
│   └── ComandoImprimir
│       ├── IMPR (imprimir)
│       ├── Valor
│       │   └── ID recuperado
│       └── Saltos
│           └── NEWL
├── PUNTO (.)
├── NEWL
└── EOF
```

Symbol table of `test/prueba_tabla_simbolos.aura`, which encrypts, decrypts, hashes, prints two variables and saves one:

```
Tabla de simbolos:
Nombre     | Tipo                        | Alcance | Declarada en linea | Usada en linea(s)
-----------+-----------------------------+---------+--------------------+------------------
secreto    | texto cifrado (chacha20)    | global  | 5                  | 9, 21
recuperado | texto descifrado (chacha20) | global  | 11                 | 15, 19
huellita   | huella (sha256)             | global  | 16                 | 20
Total: 3 simbolo(s)
```

If a variable is used without being declared, its type is `desconocido` (unknown) and its declaration line says `no declarada`; if it is declared and never used, it says `sin usos` (no uses).

On Windows, if the tree lines show up as question marks, run `chcp 65001` in the terminal before running Aura.

### Error handling

For `test/error1.aura`, Aura prints each error as soon as it is found (Aura's messages are in Spanish):

```
Error 1: Error lexico en linea 6, columna 1: no se esperaba caracter no valido '@'
Error 2: Error sintactico en linea 9, columna 1: no se esperaba '5'
    Se esperaba: cifrar (cif), descifrar (dcif), codificar (cod), decodificar (dcod), probar, huella (h), identificar (ident), guardar (guar) o imprimir (impr).
Error 3: Error lexico en linea 10, columna 1: no se esperaba caracter no valido '#'
...
Error 7: Error lexico en linea 14, columna 1: no se esperaba caracter no valido '~'
```

When the analysis ends, it prints the error table, sorted by line, with the total per type:

```
Tabla de errores:
Codigo | Tipo       | Linea | Columna | Lexema | Descripcion
-------+------------+-------+---------+--------+----------------------------------------
LEX-01 | lexico     | 6     | 1       | @      | caracter no valido
SIN-01 | sintactico | 9     | 1       | 5      | la linea no empieza con una instruccion
LEX-01 | lexico     | 10    | 1       | #      | caracter no valido
LEX-01 | lexico     | 11    | 1       | *      | caracter no valido
LEX-01 | lexico     | 12    | 1       | `      | caracter no valido
LEX-01 | lexico     | 13    | 1       | ^      | caracter no valido
LEX-01 | lexico     | 14    | 1       | ~      | caracter no valido
Total: 7 error(es): 6 lexico(s) y 1 sintactico(s)
Se omitieron 1 error(es) en cascada, que eran consecuencia de un error anterior en un bloque.

Analisis terminado con 7 error(es): 6 lexico(s) y 1 sintactico(s)

El programa no se ejecuto porque tiene errores.
```

- **Error codes:** `LEX-01` to `LEX-04` for lexical errors (invalid character, unclosed quote, double quotes, accent or ñ outside quotes) and `SIN-01` to `SIN-10` for syntax errors.
- **What was expected:** below almost every syntax error, Aura lists what could go in that place; quote and accent errors give a suggestion.
- **Cascading errors:** if an error happens inside a block, the following lines of that block are not reported as new errors; the total number skipped is shown at the end.
- **Limit:** at most 50 errors are reported.

### Repository structure

```
Aura/
├── README.md
├── arquitectura.png                  architecture diagram
├── src/                              final version of the compiler
│   ├── Grammar.jj                    tokens, grammar, error handling, syntax tree,
│   │                                 symbol table, error table, menu and main
│   ├── Cripto.java                   execution engine and cryptographic algorithms
│   └── MatrizPredictiva.java         FIRST, FOLLOW, LL(1) predictive table and trace
├── AnalizadorLexico/
│   └── Grammar.jj                    lexical and syntax analysis stage
│                                     (recognizes programs and reports errors, no execution)
├── AnalizadorSemantico/              final stage submission (same files as src/)
│   ├── Grammar.jj
│   ├── Cripto.java
│   └── MatrizPredictiva.java
├── docs/
│   ├── AURA_ManualTecnico.pdf        technical manual (Spanish)
│   └── AURA_ManualUsuario.pdf        user manual (Spanish)
└── test/                             sample programs
    ├── primer.aura, prueba*.aura, cesar.aura, punto.aura    correct programs
    ├── ejemplo1_cifrado_aes.aura ... ejemplo5_errores.aura  technical manual examples
    ├── prueba_tabla_simbolos.aura    symbol table with several variables
    ├── prueba_traza.aura             short program for the -traza option
    ├── prueba_ambiguedad.aura        optional block name after 'fin'
    ├── prueba_reto.aura              CTF challenge: Base64 and Caesar brute force
    ├── error1.aura, error2.aura, error3.aura                lexical and syntax errors
    ├── error_ejecucion.aura, errores_ejecucion.aura         runtime errors
    └── vacio.aura                    empty file
```

The files generated by JavaCC (`AuraParser.java`, `Token.java`, etc.), the `.class` files and the files created by the sample programs are in `.gitignore`. Any change goes in `Grammar.jj`, followed by running `javacc Grammar.jj` again.

### Documentation

- **User manual** (`docs/AURA_ManualUsuario.pdf`): installation, a first program, every operation, a CTF challenge solved step by step and how to fix the most common errors.
- **Technical manual** (`docs/AURA_ManualTecnico.pdf`): requirements, tokens and regular expressions, BNF grammar and Chomsky Normal Form, derivations, syntax diagrams, derivation trees, ambiguity, FIRST and FOLLOW sets, LL(1) predictive table, error handling, internal design and complete examples.

### Limitations

- Symmetric encryption only; no RSA or digital signatures.
- No semantic analysis: an undefined variable or a non-numeric Caesar key is detected at run time (the symbol table helps to spot them earlier).
- No conditionals, loops or functions.
- Accents and ñ are not allowed outside quotes.
- `probar` only works with Caesar.

### Academic information

Final project for the course **Formal Languages and Compilers** (*Lenguajes Formales y Compiladores*), Computer Engineering program (*Ingeniería Informática*), **Universidad Veracruzana**, 2026.

The project applies the course topics: lexical analysis (regular expressions and automata), context-free grammars, BNF and Chomsky Normal Form, derivations and derivation trees, ambiguity, LL(1) top-down parsing with FIRST and FOLLOW sets and a predictive table, parser generators (JavaCC), symbol tables and panic-mode error recovery.

### Authors

- Martha Denisse Lara Xocuis
- Alan Martínez Schleske
