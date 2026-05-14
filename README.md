1) DOM MAP (selectors to use)
========================
Theme:
- Toggle: #themeSwitch
- Body: <body> has class "dark" when dark mode active
 
Inputs:
- Bill: #billAmount ; error: #billAmountError
- Currency: #currency ; error: #currencyError ; options: INR/USD/EUR/GBP
- People: #people ; error: #peopleError
- Stars: #stars .star[data-value='N'] (role="radio", aria-checked)
- Slider: #serviceRating (range 1..10)
- Live labels: #ratingValue, #tipPercent
- Rating error: #ratingError
 
Actions/Flow:
- Submit: #calcBtn
- Reset: #resetBtn
- Confirm dialog: #confirmBox ; buttons: #confirmOk, #confirmCancel
- Celebration overlay: #celebrateOverlay (toggles class "hidden", aria-hidden)
- Feedback modal (low ratings 1–2): #feedbackModal ; textarea: #feedbackText ; buttons: #feedbackClose, #feedbackCancel, #feedbackSubmit
 
Results:
- Container: #resultsBox (class "hidden" by default, aria-hidden="true")
- Tip: #tipAmount
- Total: #totalAmount
- Per person: #perPerson
 
Footer link:
- FinanceBuzz: .tip-info a[href*='financebuzz.com']
 
Hidden/visible convention:
- Elements toggle via class "hidden" and sometimes aria-hidden.
 
========================
2) TEST CASES (TC001–TC048) — EXACT LIST
========================
Input Handling
- TC001  To verify that Alpha Tip Calculator page is displayed
- TC002  To verify all the fields are displayed and enabled
- TC003  To verify that the bill amount field accepts numeric values greater than one
- TC004  To verify that the bill amount field accepts numeric value equal to one
- TC005  To verify that the bill amount field does not accept numeric values lesser than zero
- TC006  To verify that the bill amount field does not accept numeric value equal to zero
- TC007  To verify that the bill amount field doesn't allow alphabetic chars, scientific notation, whitespace and empty field
- TC008  To verify that inline error is displayed if error/ invalid input for bill amount
- TC009  To verify that the currency dropdown is displayed when clicked
- TC010  To verify that if correct currency symbol is displayed with corresponding currency code
- TC011  To verify that same currency selector displayed across outputs
- TC012  To verify that the number of people field accepts positive numeric values greater than one
- TC013  To verify that the number of people field accepts positive numeric value equal to one
- TC014  To verify that the number of people field does not accept numeric values lesser than zero
- TC015  To verify that the number of people field does not accept numeric value equal to zero
- TC016  To verify that the number of people field doesn't allow alphabetic chars, scientific notation, whitespace and empty field
- TC017  To verify that inline error is displayed if error/ invalid input for number of people field
- TC018  To verify that if service rating is clickable
- TC019  To verify that if the chosen star rating is reflected correctly out of 10
- TC020  To verify that if the chosen star rating is reflected correctly on slider and vice versa
 
Calculation Engine
- TC021  To verify that if Tip percent displays correct percentage (rating×2%) after rating selection
- TC022  To verify that if Tip percent stays within 2–20% after rating selection
- TC023  To verify that if the calculation of tip amount is correct after submission
- TC024  To verify that if the calculation of total amount (Bill+Tip) is correct after submission
- TC025  To verify that if the calculation of per person amount is correct after submission
- TC026  To verify that all monetary outputs always show exactly 2 decimal places
 
User Interaction Flow
- TC027  To verify that a confirmation popup appears before any results are shown after clicking “Submit”
- TC028  To verify that clicking “Cancel” on the confirmation popup prevents results from displaying and keeps page state unchanged
- TC029  To verify that clicking “Submit” on the popup triggers confetti/celebration and then displays the Output Panel
- TC030  To verify a sad emoji and feedback popup for ratings 1–2 (results still show)
- TC031  To verify a satisfied emoji and neutral confetti for ratings 3–5
- TC032  To verify correct emoji and light confetti for ratings 6–8
- TC033  To verify celebratory emoji and colorful confetti for ratings 9–10
- TC034  To verify boundary transitions behave correctly at ratings 2→3, 5→6, and 8→9
- TC035  To verify emoji/message/confetti appear only after confirmation and are cleared on Reset or new interaction
 
Output Display
- TC036  To verify Tip Amount, Total, and Per Person are calculated correctly for one person
- TC037  To verify Per Person split and totals when people > 1
- TC038  To verify currency symbol consistency across all outputs
- TC039  To verify Output Panel is hidden before confirmation and visible only after celebration completes
- TC040  To verify rounding/precision rules (two decimals)
 
UI/UX & Theme
- TC041  To verify Reset clears all input fields to defaults
- TC042  To verify Reset clears Output Panel, emoji, confetti, and inline errors
- TC043  To verify Reset button is enabled only when changes exist
- TC044  To verify theme switch updates UI consistently
- TC045  To verify dark mode persists across reloads
- TC046  To verify contrast, focus states, and icon visibility (visual focus; DOM assists only)
 
External Integrations
- TC047  To verify “Click Here” opens FinanceBuzz article in new tab
- TC048  To verify link accessibility and no console errors
 
========================
3) PROJECT STRUCTURE (MUST MATCH EXACTLY)
========================
Create this directory/package/class layout and DO NOT DEVIATE:
 
src/main/java/base
- DriverFactory.java
- BasePage.java
- ConfigReader.java
 
src/main/java/pages
- ThemePage.java
- InputsPage.java
- ActionsPage.java
- FeedbackPage.java
- ResultsPanelPage.java
- FooterLinksPage.java
 
src/main/java/utils
- WaitUtils.java
- JsUtils.java
- MoneyUtils.java
 
src/test/java/base
- BaseTest.java
- TestListener.java          // integrates Extent Reports + screenshots
 
src/test/java/tests
- SmokeTests.java
- InputHandlingTests.java
- ActionsAndFlowTests.java
- FeedbackTests.java
- ResultsPanelTests.java
- FooterLinkTests.java
- ThemeTests.java
 
src/test/resources
- config.properties
 
Project root:
- pom.xml
- testng.xml

 
