# Glosario de términos

Términos técnicos usados en el proyecto, explicados de forma sencilla.

## Inteligencia Artificial y entrenamiento (Colab)

- **Visión artificial (Computer Vision):** campo de la IA que permite que una
  máquina interprete imágenes de una cámara.
- **Clasificación de imágenes:** técnica de visión artificial que asigna una
  imagen a una categoría. En este proyecto: PET, orgánico u otros.
- **Modelo:** el "cerebro" entrenado que, dada una imagen, predice su categoría.
- **Transfer learning (aprendizaje por transferencia):** reutilizar un modelo ya
  entrenado con millones de imágenes y adaptarlo a nuestro problema con pocas
  fotos. Ahorra datos y tiempo.
- **MobileNetV2:** arquitectura de red neuronal ligera, diseñada para funcionar
  en teléfonos. Es la base de nuestro modelo.
- **Backbone:** la parte preentrenada del modelo que ya sabe "ver" formas y
  texturas. La congelamos y solo entrenamos la parte final.
- **Fine-tuning (ajuste fino):** segunda fase del entrenamiento donde se
  "descongelan" algunas capas del backbone y se ajustan un poco a nuestros
  datos, con un ritmo de aprendizaje bajo, para mejorar la precisión.
- **Época (epoch):** una pasada completa del modelo por todo el conjunto de
  entrenamiento. Se entrena durante varias épocas.
- **Aumento de datos (data augmentation):** crear variaciones de las fotos
  (girarlas, cambiar brillo, zoom) para que el modelo aprenda con más variedad
  sin tomar más fotos.
- **Conjunto de entrenamiento / validación / prueba (train/val/test):** las fotos
  se dividen en tres grupos: uno para aprender, uno para ajustar, y uno para
  evaluar con datos nunca vistos.
- **Fuga de datos (data leakage):** error en el que fotos muy parecidas aparecen
  en entrenamiento y en prueba a la vez, inflando falsamente la precisión. Se
  evita agrupando por objeto físico.
- **Matriz de confusión:** tabla que muestra los aciertos y errores del modelo
  por categoría. Sirve para detectar errores peligrosos.
- **Confianza (confidence):** probabilidad que da el modelo a su predicción
  (0 a 1). Una confianza alta significa que está seguro.
- **Margen:** diferencia de confianza entre la primera y la segunda categoría
  más probable. Un margen alto significa que la decisión es clara.
- **Umbral (threshold):** valor mínimo de confianza/margen para aceptar una
  predicción. Por debajo, el sistema la trata como "duda" y no actúa.
- **Softmax:** función que convierte las salidas del modelo en probabilidades
  que suman 1.
- **Normalización:** ajustar los valores de los píxeles a un rango fijo
  (aquí, [-1, 1]) antes de dárselos al modelo. Debe ser igual en el
  entrenamiento y en la app.
- **TensorFlow / Keras:** librerías de Python para crear y entrenar modelos de IA.
- **TensorFlow Lite (TFLite / LiteRT):** versión ligera del modelo, optimizada
  para correr dentro de un teléfono sin Internet.
- **Cuantización:** técnica que reduce el tamaño del modelo y lo acelera,
  perdiendo muy poca precisión.
- **Google Colab:** entorno gratuito en el navegador para entrenar modelos con
  GPU, sin instalar nada en el PC.

## Aplicación Android

- **Android Studio:** programa oficial para desarrollar aplicaciones Android.
- **Kotlin:** lenguaje de programación usado para la app.
- **Jetpack Compose:** forma moderna de construir las pantallas (interfaz) de la
  app en Kotlin, escribiendo la UI como código.
- **Material 3 (Material Design):** guía de diseño visual de Google (colores,
  botones, tarjetas) que usa la app.
- **CameraX:** librería de Android para usar la cámara de forma sencilla.
- **ImageAnalysis:** componente de CameraX que entrega los fotogramas de la
  cámara al modelo para analizarlos.
- **Composable:** una función que describe un trozo de interfaz en Jetpack
  Compose (por ejemplo, una pantalla o un botón).
- **ViewModel / estado:** mecanismo para guardar y manejar los datos que la
  pantalla muestra.
- **Room:** librería que guarda datos de forma permanente en el teléfono (base
  de datos local). Aquí almacena las estadísticas de la trivia.
- **KSP:** herramienta que genera código automáticamente, necesaria para que
  Room funcione.
- **APK:** el archivo instalable de la app Android.
- **Gradle:** sistema que compila el proyecto y gestiona sus dependencias
  (librerías externas).
- **Dependencia:** una librería externa que el proyecto usa (por ejemplo,
  TensorFlow Lite u OkHttp).
- **Depuración USB / inalámbrica:** formas de instalar y probar la app en un
  celular real desde Android Studio.

## Comunicación y hardware

- **ESP32:** microcontrolador con Wi-Fi que recibe las órdenes de la app y
  mueve los servomotores.
- **Microcontrolador:** pequeña computadora que controla componentes físicos.
- **Servomotor (servo):** motor que gira a un ángulo preciso; abre y cierra las
  tapas de las canecas.
- **PWM:** tipo de señal eléctrica con la que se controla la posición del servo.
- **Access Point (AP):** modo en que el ESP32 crea su propia red Wi-Fi para que
  el celular se conecte directamente a él.
- **Wi-Fi:** tecnología usada para la comunicación entre el celular y el ESP32.
- **WebSocket:** canal de comunicación bidireccional en tiempo real entre la app
  y el ESP32.
- **JSON:** formato de texto para los mensajes entre la app y el ESP32
  (por ejemplo, la orden de abrir una caneca).
- **OkHttp:** librería de Android usada para la conexión WebSocket.
- **ArduinoJson:** librería del ESP32 para leer y escribir los mensajes JSON.
- **ACK (acknowledgement):** mensaje de confirmación que el ESP32 envía de vuelta
  a la app (recibí la orden / abrí / cerré).
- **Idempotencia:** propiedad por la que repetir una misma orden (mismo id) no
  la ejecuta dos veces. Evita aperturas accidentales duplicadas.
- **Máquina de estados:** modelo que define los estados posibles del sistema
  (cerrado, abriendo, abierto) y las reglas seguras de transición.
- **Timeout (tiempo de espera):** límite de tiempo tras el cual, si no hay
  respuesta, el sistema vuelve a un estado seguro.

## Metodología

- **Design Thinking:** metodología de diseño centrada en el usuario, por fases
  (empatizar, definir, idear, prototipar).
- **Matriz ERIC:** herramienta para comparar y elegir entre alternativas.
- **Prototipo:** versión funcional preliminar del sistema para probar la idea.
