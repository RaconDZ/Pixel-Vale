# Player Animation Timing Prototype

This prototype replaces distance-accumulated stride timing with a movement-only elapsed-time clock.

## Changes
- Walk and run animation phase are driven by elapsed movement time, not distance moved per rendered frame.
- The clock advances only when the hero actually moves.
- Walk and run use separate cycle rates; running has a stronger synchronized hop.
- The outer hero hop and segmented limb animation share the same phase.
- Idle breathing/blinking and evolution aura continue to use world time.
- Invalid elapsed-time and tile-size inputs are clamped safely.

## Validation
- Added unit tests for idle, walk, run, hop bounds, and invalid inputs.
- Full Android Gradle build still needs to run in GitHub Actions.
