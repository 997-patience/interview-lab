"""Exercise the packaged stdio MCP server as a separate process."""
import json
import os
import queue
import subprocess
import sys
import threading
from pathlib import Path

jar = Path(__file__).resolve().parents[3] / "target" / "interview-mcp-server-1.0.0.jar"
p = subprocess.Popen(["java", "-jar", str(jar)], stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                     stderr=subprocess.PIPE, text=True, encoding="utf-8", bufsize=1)
responses = queue.Queue()
stderr = []

def read_stdout():
    for line in p.stdout:
        try:
            responses.put(json.loads(line))
        except json.JSONDecodeError:
            responses.put({"invalid_stdout": line})

def read_stderr():
    stderr.extend(p.stderr)

threading.Thread(target=read_stdout, daemon=True).start()
threading.Thread(target=read_stderr, daemon=True).start()

def send(msg):
    p.stdin.write(json.dumps(msg, ensure_ascii=False, separators=(",", ":")) + "\n")
    p.stdin.flush()

def ask(id, method, params=None):
    send({"jsonrpc":"2.0", "id":id, "method":method, "params":params or {}})
    response = responses.get(timeout=20)
    assert response.get("id") == id and "result" in response, response
    return response["result"]

try:
    init = ask(1, "initialize", {"protocolVersion":"2024-11-05", "capabilities":{},
                                  "clientInfo":{"name":"interview-test", "version":"1.0.0"}})
    assert init["protocolVersion"] == "2024-11-05", init
    assert "tools" in init["capabilities"], init
    print("initialize: protocol=" + init["protocolVersion"])
    send({"jsonrpc":"2.0", "method":"notifications/initialized"})
    tools = ask(2, "tools/list")
    assert {tool["name"] for tool in tools["tools"]} == {"list_questions", "get_question"}, tools
    print("tools/list: list_questions, get_question")
    found = ask(3, "tools/call", {"name":"list_questions", "arguments":{"keyword":"Redis"}})
    assert "redis-01" in found["content"][0]["text"] and not found.get("isError"), found
    print("tools/call list_questions: Redis 题目已返回")
    detail = ask(4, "tools/call", {"name":"get_question", "arguments":{"id":"java-01"}})
    assert "HashMap" in detail["content"][0]["text"] and not detail.get("isError"), detail
    print("tools/call get_question: java-01 参考要点已返回")
    missing = ask(5, "tools/call", {"name":"get_question", "arguments":{"id":"no-such-id"}})
    assert missing.get("isError") is True, missing
    print("tools/call get_question: 不存在的题目返回错误")
    p.stdin.close()
    p.wait(timeout=10)
    assert p.returncode == 0, (p.returncode, stderr)
    assert responses.empty(), "Unexpected stdout after requests"
    print("stdio 关闭后服务正常退出；测试通过")
finally:
    if p.poll() is None:
        p.kill()
        p.wait()
