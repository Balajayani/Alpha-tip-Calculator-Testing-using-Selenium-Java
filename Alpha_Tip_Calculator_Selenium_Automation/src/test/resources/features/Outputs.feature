@ui @outputs @smoke
Feature: Output display behaviors for ALPHA Tip Calculator

  Background:
    Given I open the ALPHA Tip Calculator page

  @ui @outputs @smoke
  Scenario: TC038 - Currency symbol consistency across all outputs
    When I enter a valid bill amount "123.45"
    And I select a valid non-default currency option
    And I enter a valid people count "3"
    And I submit the calculation and confirm if prompted
    Then the results panel becomes visible
    And the currency symbol in results is consistent with the selected currency

  @ui @outputs @smoke
  Scenario: TC039 - Output panel hidden before confirmation and visible only after confetti completes
    When I enter a valid bill amount "250"
    And I select a valid non-default currency option
    And I enter a valid people count "5"
    And I click Submit
    Then the confirm dialog appears
    And the results panel is hidden
    When I confirm the calculation
    And I wait for the celebration overlay to finish
    Then the results panel becomes visible