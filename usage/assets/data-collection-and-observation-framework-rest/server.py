from flask import Flask, request, jsonify
from dateutil import parser
from datetime import timedelta, timezone
import random

app = Flask(__name__)

# Number of points per response, must be >= 2
NUM_POINTS_PER_RESPONSE = 3

@app.route('/measurements')
def measurements():
    sensor_id = request.args.get('sensor')
    start_str = request.args.get('start')
    end_str = request.args.get('end')

    start_time = parser.isoparse(start_str)
    end_time = parser.isoparse(end_str)

    # Convert naive datetimes to timezone-aware (UTC)
    if start_time.tzinfo is None:
        start_time = start_time.replace(tzinfo=timezone.utc)
    if end_time.tzinfo is None:
        end_time = end_time.replace(tzinfo=timezone.utc)

    # Calculate interval
    total_seconds = (end_time - start_time).total_seconds()
    interval = total_seconds / (NUM_POINTS_PER_RESPONSE - 1)

    # Generate equally spaced times
    times = [start_time + timedelta(seconds=interval * i) for i in range(NUM_POINTS_PER_RESPONSE)]
    data = []
    for t in times:
        value = random.uniform(200, 230)
        data.append({'time': t.isoformat(), 'value': round(value, 2)})

    return jsonify(data)

if __name__ == '__main__':
    app.run(host='0.0.0.0', port=5001, debug=True)