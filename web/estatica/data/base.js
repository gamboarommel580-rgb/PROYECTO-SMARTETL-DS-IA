// Dataset base del proyecto (copia de data/*.csv)
const BASE={
est:String.raw`id,nombres,apellidos,edad,carrera,semestre,promedio
0000000008,Alumno08,Ejemplo,24,Ingenieria de Software,7,8.40
0000000004,Alumno04,Ejemplo,22,Ingenieria de Software,5,7.80
0000000012,Alumno12,Ejemplo,19,Ingenieria de Software,1,7.20
0000000002,Alumno02,Ejemplo,21,Ingenieria de Software,4,8.50
0000000003,Alumno03,Ejemplo,19,Ingenieria de Software,2,9.70
0000000001,Alumno01,Ejemplo,20,Ingenieria de Software,3,9.20
0000000010,Alumno10,Ejemplo,20,Ingenieria de Software,3,9.10
0000000014,Alumno14,Ejemplo,22,Ingenieria de Software,5,6.90
0000000005,Alumno05,Ejemplo,20,Ingenieria de Software,3,8.90
0000000011,Alumno11,Ejemplo,21,Ingenieria de Software,4,8.00
0000000013,Alumno13,Ejemplo,23,Ingenieria de Software,6,9.50
0000000015,Alumno15,Ejemplo,20,Ingenieria de Software,2,7.70
0000000005,Alumno05,Ejemplo,20,Ingenieria de Software,3,8.90
0000000006,Alumno06,Ejemplo,15,Ingenieria de Software,1,8.00
0000000007,Alumno07,Ejemplo,23,Ingenieria de Software,6,10.50
ID_INVALIDO,Alumno08,Ejemplo,20,Ingenieria de Software,3,8.10
0000000009,,Ejemplo,21,Ingenieria de Software,3,8.20`,
asi:String.raw`codigo,nombre,nivel,creditos
IS101,Programacion I,1,5
IS102,Programacion II,2,5
ED201,Estructuras de Datos,3,5
BD201,Base de Datos,3,4
AL301,Algoritmos,4,5
MD101,Matematica Discreta,1,4
SO301,Sistemas Operativos,4,5
IS401,Ingenieria de Software,5,5`,
mat:String.raw`estudiante,asignatura,periodo,estado
0000000001,IS101,2026A,ACTIVA
0000000002,IS102,2026A,ACTIVA
0000000003,ED201,2026A,ACTIVA
0000000004,BD201,2026A,ACTIVA
0000000099,IS101,2026A,ACTIVA
0000000005,ZZ999,2026A,ACTIVA
0000000005,IS101,2026A,OTRO
0000000008,AL301,2026A,ACTIVA
0000000010,MD101,2026A,ACTIVA
0000000012,IS101,2026B,RETIRADA`,
pre:String.raw`origen,dependiente
IS101,IS102
IS102,ED201
ED201,BD201
ED201,AL301
MD101,ED201
ED201,SO301
BD201,IS401
AL301,IS401`
};
