# ============================================================
# ДОДАТИ ДО camera_server.py НА NanoPi (якщо ще не додано)
# Вставити перед if __name__ == '__main__': або перед app.run()
# ============================================================

from flask import jsonify

@app.route('/api/buttons')
@login_required
def api_buttons():
    """API для Android-віджету. Повертає список кнопок керування."""
    buttons = [
        {'id': 'gate1',  'name': 'Ворота 1', 'icon': '🚗'},
        {'id': 'gate2',  'name': 'Ворота 2', 'icon': '🏠'},
        {'id': 'wicket', 'name': 'Калітка',  'icon': '🚶'},
    ]
    return jsonify({'buttons': buttons, 'version': '4.4.1'})


@app.route('/api/status')
@login_required
def api_status():
    """Перевірка статусу сервера."""
    return jsonify({'status': 'online', 'version': '4.4.1'})

# ============================================================
# Після додавання:
#   sudo systemctl restart camera-server
# Перевірити:
#   curl -k https://localhost:5000/api/buttons
# ============================================================
