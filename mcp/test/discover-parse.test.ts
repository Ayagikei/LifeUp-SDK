import assert from "node:assert/strict"
import { test } from "node:test"
import { parseHostInput } from "../src/config.ts"
import { LifeUpClient } from "../src/client.ts"
import { parseCloudService } from "../src/discover.ts"

test("reads TXT port and prefers IPv4", () => {
  assert.deepEqual(
    parseCloudService({
      name: "lifeup_cloud",
      addresses: ["fe80::1", "192.168.1.8"],
      txt: { port: "13276" },
    }),
    { host: "192.168.1.8", port: 13276, name: "lifeup_cloud" },
  )
})

test("uses TXT HTTP port, not the dummy NSD listen port", () => {
  // Live capture 2026-08-18: dns-sd showed Android_S74K12OK.local.:38017 + TXT port=13276
  assert.deepEqual(
    parseCloudService({
      name: "lifeup_cloud",
      addresses: ["fe80::b484:9ff:fec4:8634", "192.168.31.20"],
      txt: { port: "13276" },
    }),
    { host: "192.168.31.20", port: 13276, name: "lifeup_cloud" },
  )
})

test("rejects missing name, port, or address", () => {
  assert.equal(parseCloudService({ name: "other", txt: { port: "13276" }, addresses: ["1.1.1.1"] }), null)

  assert.equal(parseCloudService({ name: "lifeup_cloud", txt: {}, addresses: ["1.1.1.1"] }), null)
  assert.equal(parseCloudService({ name: "lifeup_cloud", txt: { port: "13276" }, addresses: [] }), null)
})

test("falls back to TXT ipv4 when addresses are empty", () => {
  assert.deepEqual(
    parseCloudService({
      name: "lifeup_cloud",
      addresses: [],
      txt: { port: "13276", ipv4: "192.168.14.166" },
    }),
    { host: "192.168.14.166", port: 13276, name: "lifeup_cloud" },
  )
})

test("IPv6-only discovery yields a usable address for HTTP and websocket URLs", () => {
  const endpoint = parseCloudService({
    name: "lifeup_cloud", addresses: ["fe80::1", "fd00:0:0:0:0:0:0:31"], txt: { port: "13276" },
  })
  assert.ok(endpoint)
  assert.equal(parseCloudService({ name: "lifeup_cloud", addresses: ["fe80::1"], txt: { port: "13276" } }), null)
  const target = parseHostInput(`${endpoint.host}:${endpoint.port}`)
  assert.equal(target.host, "[fd00::31]")
  assert.equal(new LifeUpClient(endpoint.host, endpoint.port, undefined).baseUrl, "http://[fd00::31]:13276")
  assert.deepEqual(parseHostInput("fd00::31"), target)
})

test("skip malformed TXT host or port and keep a real IPv4 ahead of IPv6", () => {
  const raw = { name: "lifeup_cloud", addresses: ["fd00::1"], txt: { port: "13276", ipv4: "10.8.0.2" } }
  assert.equal(parseCloudService(raw)?.host, "10.8.0.2")
  assert.equal(parseCloudService({ ...raw, txt: { port: "99999" } }), null)
  assert.equal(parseCloudService({ ...raw, addresses: [], txt: { port: "2048", ipv4: "10.4.600.1" } }), null)
})
