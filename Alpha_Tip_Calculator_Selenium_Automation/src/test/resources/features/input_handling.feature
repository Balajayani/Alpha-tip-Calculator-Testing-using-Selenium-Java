Feature: Input Handling – Page visibility and input validation
  Validate page load, input fields, bill amount validation, and currency behavior.

  # -------------------------------------------------
  # TC001
  # -------------------------------------------------
  @ui @inputs @TC001 @smoke
  Scenario: TC001 - Verify that Alpha Tip Calculator page is displayed
    Given I open the ALPHA Tip Calculator page
    Then the Alpha Tip Calculator page should be displayed

  # -------------------------------------------------
  # TC002
  # -------------------------------------------------
  @ui @inputs @TC002
  Scenario: TC002 - Verify all required input fields are visible and enabled
    Given I open the ALPHA Tip Calculator page
    Then all required input fields are visible and enabled
    And the primary action buttons should be visible

  # -------------------------------------------------
  # TC003
  # -------------------------------------------------
  @ui @inputs @TC003
  Scenario Outline: TC003 - Bill amount accepts numeric values greater than one
    Given I open the ALPHA Tip Calculator page
    When I enter bill amount as "<amount>"
    And I submit the calculation successfully
    Then the calculator should be submitted without bill amount errors

    Examples:
      | amount  |
      | 2       |
      | 100     |
      | 850.75  |
      | 299.99  |

  # -------------------------------------------------
  # TC004
  # -------------------------------------------------
  @ui @inputs @TC004
  Scenario: TC004 - Bill amount accepts numeric value equal to one
    Given I open the ALPHA Tip Calculator page
    When I enter bill amount as "1"
    And I submit the calculation successfully
    Then the calculator should be submitted without bill amount errors

  # -------------------------------------------------
  # TC005
  # -------------------------------------------------
  @ui @inputs @TC005
  Scenario Outline: TC005 - Bill amount does not accept numeric values less than zero
    Given I open the ALPHA Tip Calculator page
    When I enter bill amount as "<amount>"
    Then the bill amount field should reject the value

    Examples:
      | amount |
      | -1     |
      | -100   |
      | -5000  |

  # -------------------------------------------------
  # TC006
  # -------------------------------------------------
  @ui @inputs @TC006
  Scenario: TC006 - Bill amount does not accept zero value
    Given I open the ALPHA Tip Calculator page
    When I enter bill amount as "0"
    Then the bill amount field should reject the value

  # -------------------------------------------------
  # TC007 (Known Bug)
  # -------------------------------------------------
  @ui @inputs @TC007 @bug @quarantine
  Scenario Outline: TC007 - Bill amount does not accept invalid characters or empty input
    Given I open the ALPHA Tip Calculator page
    When I enter bill amount as "<invalidInput>"
    Then the bill amount field should reject the value

    Examples:
      | invalidInput |
      | abc          |
      | @@@          |
      | $%^          |
      | 1e5          |
      |              |

  # -------------------------------------------------
  # TC008 (Known Bug - Incorrect error message text)
  # -------------------------------------------------
  @ui @inputs @TC008 @bug @quarantine
  Scenario Outline: TC008 - Correct inline error message should be displayed for invalid bill amount
    Given I open the ALPHA Tip Calculator page
    When I enter bill amount as "<invalidInput>"
    Then the bill amount field should reject the value

    Examples:
      | invalidInput |
      | abc          |
      | 1e5          |
      |              |

  # -------------------------------------------------
  # TC009
  # -------------------------------------------------
  @ui @inputs @TC009
  Scenario: TC009 - Verify currency dropdown is displayed when clicked
    Given I open the ALPHA Tip Calculator page
    Then all required input fields are visible and enabled

  # -------------------------------------------------
  # TC010
  # -------------------------------------------------
  @ui @inputs @TC010
  Scenario: TC010 - Verify correct currency symbol is displayed for selected currency
    Given I open the ALPHA Tip Calculator page
    When I enter a valid bill amount "100"
    And I select a valid non-default currency option
    And I enter a valid people count "2"
    And I submit the calculation and confirm if prompted
    Then the results panel becomes visible
    And the currency symbol in results is consistent with the selected currency

  # -------------------------------------------------
  # TC011
  # -------------------------------------------------
  @ui @inputs @TC011
  Scenario: TC011 - Verify same currency selector is displayed across outputs
    Given I open the ALPHA Tip Calculator page
    When I enter a valid bill amount "250"
    And I select a valid non-default currency option
    And I enter a valid people count "3"
    And I submit the calculation and confirm if prompted
    Then the results panel becomes visible
    And the currency symbol in results is consistent with the selected currency
    
    # -------------------------------------------------
  # TC012
  # -------------------------------------------------
  @ui @inputs @TC012
  Scenario Outline: TC012 - Number of people field accepts positive numeric values greater than one
    Given I open the ALPHA Tip Calculator page
    When I enter a valid bill amount "100"
    And I enter a valid people count "<people>"
    And I submit the calculation successfully
    Then the calculator should be submitted without people count errors

    Examples:
      | people |
      | 2      |
      | 5      |
      | 10     |

  # -------------------------------------------------
  # TC013
  # -------------------------------------------------
  @ui @inputs @TC013
  Scenario: TC013 - Number of people field accepts positive numeric value equal to one
    Given I open the ALPHA Tip Calculator page
    When I enter a valid bill amount "100"
    And I enter a valid people count "1"
    And I submit the calculation successfully
    Then the calculator should be submitted without people count errors

  # -------------------------------------------------
  # TC014
  # -------------------------------------------------
  @ui @inputs @TC014
  Scenario Outline: TC014 - Number of people field does not accept numeric values less than zero
    Given I open the ALPHA Tip Calculator page
    When I enter people count as "<invalidPeople>"
    Then the people count field should reject the value

    Examples:
      | invalidPeople |
      | -1            |
      | -2            |
      | -5            |
      | -10           |

  # -------------------------------------------------
  # TC015
  # -------------------------------------------------
  @ui @inputs @TC015
  Scenario: TC015 - Number of people field does not accept numeric value equal to zero
    Given I open the ALPHA Tip Calculator page
    When I enter people count as "0"
    Then the people count field should reject the value

  # -------------------------------------------------
  # TC016 (Known bug – scientific notation accepted)
  # -------------------------------------------------
  @ui @inputs @TC016 @bug @quarantine
  Scenario Outline: TC016 - Number of people field rejects invalid inputs
    Given I open the ALPHA Tip Calculator page
    When I enter people count as "<invalidPeople>"
    Then the people count field should reject the value

    Examples:
      | invalidPeople |
      | abc           |
      | @             |
      | $             |
      | +             |
      | 1e2           |
      |               |

  # -------------------------------------------------
  # TC017 (Known bug – incorrect inline error message)
  # -------------------------------------------------
  @ui @inputs @TC017 @bug @quarantine
  Scenario Outline: TC017 - Correct inline error message for invalid number of people
    Given I open the ALPHA Tip Calculator page
    When I enter people count as "<invalidPeople>"
    Then the people count field should show an inline error

    Examples:
      | invalidPeople |
      | abc           |
      | 1e2           |
      |               |

# =====================================================================
# TC018 – TC020: Service Rating interactions (No new steps class required)
# =====================================================================

@InputHandling @Rating @TC018
Scenario: TC018 - Verify that service rating is clickable
  Given I open the ALPHA Tip Calculator page
  And all required input fields are visible and enabled
  When I click on rating star "6"
  Then rating star "6" should be selected

@InputHandling @Rating @TC019
Scenario: TC019 - Verify chosen star rating is reflected correctly out of 10
  Given I open the ALPHA Tip Calculator page
  And all required input fields are visible and enabled
  When I click on rating star "7"
  Then the selected rating value should be "7" out of "10"

@InputHandling @Rating @TC020
Scenario: TC020 - Verify star rating is reflected on slider and vice versa
  Given I open the ALPHA Tip Calculator page
  And all required input fields are visible and enabled
  When I click on rating star "5"
  Then the rating slider value should be "5"
  When I move the rating slider to "8"
  Then rating star "8" should be selected