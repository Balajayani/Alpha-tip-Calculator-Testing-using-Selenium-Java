@ui @outputs
Feature: User Interaction Flow – Confirmation, Cancel, Confetti, and Reset

  Background:
    Given I open the ALPHA Tip Calculator page

  @ui @outputs @smoke
  Scenario: TC027 - Confirmation popup appears before any results after clicking Submit
    When I enter a valid bill amount "200"
    And I select a valid non-default currency option
    And I enter a valid people count "4"
    And I set the service rating to "6"
    And I click Submit
    Then the confirm dialog appears
    And the results panel is hidden

  @ui @outputs
  Scenario: TC028 - Clicking Cancel on the confirmation popup prevents results and keeps page state unchanged
    And I capture the current input values as baseline
    When I enter a valid bill amount "180"
    And I select a valid non-default currency option
    And I enter a valid people count "3"
    And I set the service rating to "7"
    And I capture the current input values as baseline
    And I click Submit
    Then the confirm dialog appears
    When I click Cancel on the confirmation dialog
    Then the confirm dialog should be closed
    And the results panel is hidden
    And the page inputs remain unchanged from baseline

  @ui @outputs @smoke
  Scenario: TC029 - Clicking Submit on the popup triggers confetti and then displays the Output Panel
    When I enter a valid bill amount "320"
    And I select a valid non-default currency option
    And I enter a valid people count "5"
    And I set the service rating to "8"
    And I click Submit
    Then the confirm dialog appears
    When I confirm the calculation
    Then the celebration overlay should appear
    And I wait for the celebration overlay to finish
    Then the results panel becomes visible

  @ui @outputs @reset @bug @quarantine
  Scenario: TC035 - Emoji/message/confetti appear only after confirmation and are cleared on Reset; slider remains unchanged (known bug)
    When I enter a valid bill amount "150"
    And I select a valid non-default currency option
    And I enter a valid people count "2"
    And I set the service rating to "5"
    And I click Submit
    Then the confirm dialog appears
    And I capture the current input values as baseline
    When I confirm the calculation
    Then the celebration overlay should appear
    And I wait for the celebration overlay to finish
    Then the results panel becomes visible
    When I click Reset
    Then the result panel should be hidden
    And the inputs should reset to defaults except the rating slider remains unchanged