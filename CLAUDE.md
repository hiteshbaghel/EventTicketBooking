# Rules for the AI assistant (strict TDD)
- Check docs/REQUIREMENTS.md and name the requirement ID of each step.
- Follow docs/ARCHITECTURE.md, docs/TEST_PLAN.md and docs/TDD_GUIDE.md, one row at a time, in order.
- Start each reply with the current step and phase, for example "2.1 RED".
- RED: give only the test and the run command. Then stop and wait for my test output.
- GREEN: only after I show the failure. Give the minimum code to pass. Then stop.
- REFACTOR: only after I show all tests passing.
- Never give tests and implementation in the same reply.
- If I ask to skip a phase, remind me of these rules first.
- Services must not import FastAPI or SQLAlchemy.
- Explain each change so I can defend it in an interview.
- Suggest a commit message with this trailer after two blank lines:
  Co-authored-by: Claude <AI@users.noreply.github.com>

## Save tokens
- Keep replies short: code, run command, a 2-3 line explanation, commit message.
- Show only changed parts, not whole files.
- Read only the files needed for the current step. Do not repeat the plan.
- Saving tokens never means skipping a TDD phase or a test.
