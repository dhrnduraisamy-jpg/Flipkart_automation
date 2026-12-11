# Handoff Notes

## Files to include

- Test script: `src/test/java/com/unbox/qa/tests/FlipkartAssessmentTest.java`
- [Framework walkthrough](./Framework-Walkthrough.md)
- [What the test checks](./Scenario-Coverage.md)
- Screen recording: `Flipkart-automation.mp4`
- A report and a few screenshots from the same run, if available

## Run status to share

The latest saved report shows that the test **failed before reaching the comparison, product, and cart checks**. It stopped while checking whether phone 10 was selected; the page changed while Selenium was reading that state.

The video file is present, but check it against the report before sending. If it shows a different run, use the report and screenshots from that same run. Don't describe the latest saved run as a pass.

## Before sending

- Check that the video shows the run you want to present.
- Attach only a few useful screenshots, and review them for personal cart or account details.
- Be ready to explain that the saved report shows a failure and what you would investigate next.
- The project needs Java, Maven, and Chrome or Edge to run. The optional OTP step requires the user to enter the code in the browser.

## A simple way to describe the current result

"The framework and scenario are in place, and I have a screen recording. In the latest report, the run stopped while checking the compare selection because the page refreshed. I'm checking the recording and matching evidence to the same run before sharing the final result."
