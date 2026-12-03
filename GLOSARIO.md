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
  (0 a 1). Una confianza alta significa que está se
