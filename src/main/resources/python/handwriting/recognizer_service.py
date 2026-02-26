#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Flask service sử dụng kanjidraw để nhận dạng kanji viết tay.
"""

import os
import sys
from pathlib import Path
from flask import Flask, jsonify, request
from flask_cors import CORS

# Bảo đảm ưu tiên sử dụng bản kanjidraw đóng gói cùng dự án
LOCAL_LIB_PATH = Path(__file__).resolve().parent / "kanjidraw"
sys.path.insert(0, str(LOCAL_LIB_PATH.parent))

from kanjidraw import matches, fuzzy_matches, strict_matches_offby1, fuzzy_matches_offby1

app = Flask(__name__)
CORS(app)  # Cho phép CORS từ frontend

@app.route('/health', methods=['GET'])
def health():
    """Health check endpoint."""
    return jsonify({"status": "ok", "service": "kanjidraw-recognizer"})

@app.route('/recognize', methods=['POST'])
def recognize():
    """
    Nhận dữ liệu strokes và trả về danh sách kanji candidates.
    
    Request body:
    {
        "width": 400,
        "height": 400,
        "strokes": [
            {
                "points": [
                    {"x": 10, "y": 20, "t": 1234567890},
                    {"x": 50, "y": 100, "t": 1234567900}
                ]
            },
            ...
        ],
        "fuzzy": false,      # Optional: bỏ qua thứ tự nét
        "offby1": false,     # Optional: cho phép ±1 nét
        "maxResults": 20     # Optional: số lượng kết quả tối đa
    }
    
    Response:
    {
        "candidates": [
            {
                "character": "人",
                "score": 95.5,
                "strokeCount": 2
            },
            ...
        ]
    }
    """
    try:
        payload = request.get_json(silent=True) or {}
        strokes_data = payload.get("strokes", [])
        
        if not strokes_data:
            return jsonify({"candidates": []}), 200
        
        # Chuyển đổi từ format frontend sang format kanjidraw
        # Frontend: strokes = [{points: [{x, y, t}, ...]}, ...]
        # kanjidraw: strokes = [[x1, y1, x2, y2], ...]
        kanji_strokes = []
        for stroke in strokes_data:
            points = stroke.get("points", [])
            if len(points) < 2:
                continue
            
            # Lấy điểm đầu và điểm cuối của stroke
            first_point = points[0]
            last_point = points[-1]
            
            # Chuyển đổi tọa độ từ canvas size về 0-255 (kanjidraw format)
            width = payload.get("width", 400)
            height = payload.get("height", 400)
            
            x1 = int((first_point.get("x", 0) / width) * 255)
            y1 = int((first_point.get("y", 0) / height) * 255)
            x2 = int((last_point.get("x", 0) / width) * 255)
            y2 = int((last_point.get("y", 0) / height) * 255)
            
            kanji_strokes.append([x1, y1, x2, y2])
        
        if not kanji_strokes:
            return jsonify({"candidates": []}), 200
        
        # Lấy options (mặc định bật fuzzy + offby1 để dễ nhận dạng)
        fuzzy = payload.get("fuzzy")
        offby1 = payload.get("offby1")

        if fuzzy is None:
            fuzzy = True
        if offby1 is None:
            offby1 = True
        max_results = payload.get("maxResults", 20)
        
        # Gọi hàm matching từ kanjidraw
        if offby1:
            if fuzzy:
                results = fuzzy_matches_offby1(kanji_strokes, max_results=max_results)
            else:
                results = strict_matches_offby1(kanji_strokes, max_results=max_results)
        else:
            if fuzzy:
                results = fuzzy_matches(kanji_strokes, max_results=max_results)
            else:
                results = matches(kanji_strokes, max_results=max_results)
        
        # Chuyển đổi kết quả về format response
        candidates = []
        for score, kanji_char in results:
            candidates.append({
                "character": kanji_char,
                "score": round(score, 2),
                "strokeCount": len(kanji_strokes)
            })
        
        return jsonify({"candidates": candidates}), 200
        
    except Exception as e:
        import traceback
        error_msg = str(e)
        traceback.print_exc()
        return jsonify({
            "error": error_msg,
            "candidates": []
        }), 500

if __name__ == "__main__":
    port = int(os.environ.get("HANDWRITING_PORT", "5001"))
    app.run(host="0.0.0.0", port=port, debug=True)

