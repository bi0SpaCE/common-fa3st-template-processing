import paho.mqtt.client as mqtt
import time
import random

broker_address = "localhost"
port = 1883
sensors = ["34805d71-48ae-47d3-b3a0-c7a5a6b605cc", "f887ee48-e744-47b9-b78b-5ee41743e108"] 

client = mqtt.Client()
client.connect(broker_address, port)

try:
    while True:
        for sensor in sensors:
            value = random.uniform(-1e6, 1e6)  # Random double
            client.publish("sensors/" + sensor, str(value))
        time.sleep(1)
except KeyboardInterrupt:
    pass
finally:
    client.disconnect()