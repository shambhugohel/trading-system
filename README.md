# High-Frequency Trading FIX Engine

A Java-based FIX engine architecture designed for ultra-low latency and garbage-free operations, optimized for eventual integration with LMAX Disruptor or Aeron.

## Features
- **Test-First Design**: E2E behavior-driven testing using Cucumber.
- **Zero-Allocation Ready**: Uses mutable POJOs and primitives to avoid autoboxing and GC pauses.
- **Granular Metrics**: Integrates `HdrHistogram` for zero-allocation nanosecond latency percentiles (p50, p90, p99, p99.9).
- **Compliant Error Routing**: Split Protocol and Business validations that route to outbound `Session` rejects.
- **State Replay Deduplication**: Stores full state (`DedupEntry`) capable of replaying exact `ExecutionReport`s on `PossDupFlag=Y`.

## Architecture
- `com.fixengine.pipeline`: Core `FixMessageHandler` orchestrating the flow.
- `com.fixengine.validation`: Split `ProtocolValidation` and `BusinessValidation`.
- `com.fixengine.dedup`: `DeduplicationService` for idempotent processing and response replay.
- `com.fixengine.mapper`: Translates raw FIX maps to `DomainEvent`s.
- `com.fixengine.metrics`: Contains `LatencyTracker` wrapping `HdrHistogram`.

## Quick Start
Build the project and run the tests (Unit, Benchmark, and Cucumber E2E):
```bash
./gradlew clean test
```
