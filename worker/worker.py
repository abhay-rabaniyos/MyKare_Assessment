import json
import os
import time

import pika
import pymysql


RABBIT_HOST = os.getenv("RABBITMQ_HOST", "localhost")
RABBIT_PORT = int(os.getenv("RABBITMQ_PORT", "5672"))
RABBIT_USER = os.getenv("RABBITMQ_USERNAME", "guest")
RABBIT_PASSWORD = os.getenv("RABBITMQ_PASSWORD", "guest")
EXCHANGE = os.getenv("RABBITMQ_EXCHANGE", "mycare.appointments")
QUEUE = os.getenv("RABBITMQ_CREATED_QUEUE", "appointment.created")
ROUTING_KEY = os.getenv("RABBITMQ_CREATED_ROUTING_KEY", "appointment.created")

DB_HOST = os.getenv("DB_HOST", "localhost")
DB_PORT = int(os.getenv("DB_PORT", "3306"))
DB_NAME = os.getenv("DB_NAME", "mycare_assessment")
DB_USERNAME = os.getenv("DB_USERNAME", "root")
DB_PASSWORD = os.getenv("DB_PASSWORD", "admin123")


def db_connection():
    return pymysql.connect(
        host=DB_HOST,
        port=DB_PORT,
        user=DB_USERNAME,
        password=DB_PASSWORD,
        database=DB_NAME,
        autocommit=False,
        cursorclass=pymysql.cursors.DictCursor,
    )


def mark_processed(event):
    appointment_id = event["appointmentId"]
    with db_connection() as connection:
        with connection.cursor() as cursor:
            cursor.execute(
                "update appointments set processing_status = %s, updated_at = utc_timestamp() where id = %s",
                ("PROCESSED", appointment_id),
            )
            cursor.execute(
                """
                insert into appointment_logs (appointment_id, action, message, created_at)
                values (%s, %s, %s, utc_timestamp())
                """,
                (
                    appointment_id,
                    "NOTIFICATION_SENT",
                    f"Notification processed for {event.get('userEmail')}",
                ),
            )
        connection.commit()


def mark_failed(appointment_id, message):
    with db_connection() as connection:
        with connection.cursor() as cursor:
            cursor.execute(
                "update appointments set processing_status = %s, updated_at = utc_timestamp() where id = %s",
                ("FAILED", appointment_id),
            )
            cursor.execute(
                """
                insert into appointment_logs (appointment_id, action, message, created_at)
                values (%s, %s, %s, utc_timestamp())
                """,
                (appointment_id, "NOTIFICATION_FAILED", message[:500]),
            )
        connection.commit()


def handle_message(channel, method, properties, body):
    event = json.loads(body.decode("utf-8"))
    appointment_id = event.get("appointmentId")
    try:
        print(f"Processing appointment notification event: {event}", flush=True)
        time.sleep(1)
        mark_processed(event)
        channel.basic_ack(delivery_tag=method.delivery_tag)
        print(f"Appointment {appointment_id} processed", flush=True)
    except Exception as exc:
        print(f"Failed appointment {appointment_id}: {exc}", flush=True)
        if appointment_id:
            mark_failed(appointment_id, str(exc))
        channel.basic_nack(delivery_tag=method.delivery_tag, requeue=False)


def main():
    credentials = pika.PlainCredentials(RABBIT_USER, RABBIT_PASSWORD)
    parameters = pika.ConnectionParameters(host=RABBIT_HOST, port=RABBIT_PORT, credentials=credentials)
    connection = pika.BlockingConnection(parameters)
    channel = connection.channel()
    channel.exchange_declare(exchange=EXCHANGE, exchange_type="direct", durable=True)
    channel.queue_declare(queue=QUEUE, durable=True)
    channel.queue_bind(queue=QUEUE, exchange=EXCHANGE, routing_key=ROUTING_KEY)
    channel.basic_qos(prefetch_count=1)
    channel.basic_consume(queue=QUEUE, on_message_callback=handle_message)
    print("Python worker waiting for appointment events", flush=True)
    channel.start_consuming()


if __name__ == "__main__":
    main()
