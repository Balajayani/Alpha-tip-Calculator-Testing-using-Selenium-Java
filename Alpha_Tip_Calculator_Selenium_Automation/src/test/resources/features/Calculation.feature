@calculation
Feature: Calculation - Tip Percentage and Monetary Calculations
  As a user of the ALPHA Tip Calculator
  I want the calculation engine to derive the tip percent from my rating
  And compute tip amount, total amount, and per-person splits correctly with proper formatting

  Background:
    Given I open the ALPHA Tip Calculator page

  @calculation @positive
  Scenario Outline: TC021 - Tip percent is derived as rating × 2% after selecting a rating
    When I select a service rating of <rating> stars
    Then the tip percent indicator reflects rating times 2 percent

    Examples:
      | rating |
      | 10     |
      | 5      |
      | 6      |

  @calculation @boundary @positive
  Scenario Outline: TC022 - Tip percent stays within 2% to 20% inclusive for min/max ratings
    When I select a service rating of <rating> stars
    Then the tip percent indicator is within 2% and 20% inclusive

    Examples:
      | rating |
      | 1      |
      | 10     |

  @calculation @positive @tip @rounding @currency
  Scenario Outline: TC023 - Tip amount calculation is correct after submission
    When I enter a valid bill amount "<bill>"
    And I enter a valid people count "<people>"
    And I set the service rating to "<rating>"
    And I select a valid non-default currency option
    And I click Submit
    Then the confirm dialog appears
    When I confirm the calculation
    Then the celebration overlay should appear
    And I wait for the celebration overlay to finish
    Then the results panel becomes visible
    And the displayed tip amount equals "<expected_tip>"

    Examples:
      | bill    | people | rating | expected_tip |
      | 1000    | 4      | 10     | 200          |
      | 850.75  | 1      | 5      | 85.08        |
      | 299.99  | 2      | 6      | 36           |  # corrected (12% of 299.99 ≈ 36.00)

  @calculation @positive @total @rounding @currency
  Scenario Outline: TC024 - Total amount (Bill + Tip) is correct after submission
    When I enter a valid bill amount "<bill>"
    And I enter a valid people count "<people>"
    And I set the service rating to "<rating>"
    And I select a valid non-default currency option
    And I click Submit
    Then the confirm dialog appears
    When I confirm the calculation
    Then the celebration overlay should appear
    And I wait for the celebration overlay to finish
    Then the results panel becomes visible
    And the displayed total amount equals "<expected_total>"

    Examples:
      | bill    | people | rating | expected_total |
      | 1000    | 4      | 10     | 1200           |
      | 850.75  | 1      | 5      | 935.83         |
      | 299.99  | 2      | 6      | 335.99         |  # corrected (299.99 + 36.00)

  @calculation @positive @split @rounding @currency
  Scenario Outline: TC025 - Per person amount is correct after submission
    When I enter a valid bill amount "<bill>"
    And I enter a valid people count "<people>"
    And I set the service rating to "<rating>"
    And I select a valid non-default currency option
    And I click Submit
    Then the confirm dialog appears
    When I confirm the calculation
    Then the celebration overlay should appear
    And I wait for the celebration overlay to finish
    Then the results panel becomes visible
    And the displayed per person amount equals "<expected_per_person>"

    Examples:
      | bill    | people | rating | expected_per_person |
      | 1000    | 4      | 10     | 300                 |
      | 850.75  | 1      | 5      | 935.83              |
      | 299.99  | 2      | 6      | 167.99              |  # corrected (335.99 / 2 ≈ 167.99)

  @calculation @formatting @currency @rounding
  Scenario Outline: TC026 - All monetary outputs always show exactly 2 decimal places
    When I enter a valid bill amount "<bill>"
    And I enter a valid people count "<people>"
    And I set the service rating to "<rating>"
    And I select a valid non-default currency option
    And I click Submit
    Then the confirm dialog appears
    When I confirm the calculation
    Then the celebration overlay should appear
    And I wait for the celebration overlay to finish
    Then the results panel becomes visible
    And all monetary outputs show exactly two decimal places

    Examples:
      | bill    | people | rating |
      | 1000    | 4      | 10     |
      | 850.75  | 1      | 5      |
      | 299.99  | 2      | 6      |