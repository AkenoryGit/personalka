"""Loopback only, launched by AssistantMcpPilot.kt. Synthetic credentials via stdin, never argv."""
import asyncio
import json
import sys

import httpx
from mcp import ClientSession
from mcp.client.streamable_http import streamable_http_client


async def run():
    data = json.load(sys.stdin)
    url = f"http://127.0.0.1:{int(data['port'])}/mcp"
    headers = {"Authorization": "Bearer " + data["token"]}
    async with httpx.AsyncClient(headers=headers, trust_env=False, timeout=10) as http:
        async with streamable_http_client(url, http_client=http) as (read, write, _):
            async with ClientSession(read, write) as session:
                await session.initialize()
                names = {t.name for t in (await session.list_tools()).tools}
                assert {"schedule_read", "competition_search", "competition_roster",
                        "results_preview", "results_status", "results_cancel"} <= names
                assert not ({"delete_client", "results_commit", "sql"} & names)
                reply = await session.call_tool(data["tool"], data["input"])
                assert not reply.isError
                print(json.dumps(reply.structuredContent))


if __name__ == "__main__":
    asyncio.run(run())
