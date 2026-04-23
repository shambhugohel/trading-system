Feature: FIX Message Processing

  Scenario: Processing a valid New Order Single (35=D)
    Given the FIX engine is initialized
    When it receives the raw FIX message "8=FIX.4.4|9=000|35=D|11=ORDER123|55=AAPL|54=1|38=100|"
    Then the engine should publish an OrderReceived event
    And the event should contain an order for "AAPL" with quantity 100
    
  Scenario: Processing an invalid FIX message missing a mandatory field
    Given the FIX engine is initialized
    When it receives the raw FIX message "8=FIX.4.4|9=000|35=D|11=ORDER123|54=1|38=100|"
    Then the engine should handle a ValidationException
    And no events should be published

  Scenario: Processing a Logon message (35=A)
    Given the FIX engine is initialized
    When it receives the raw FIX message "8=FIX.4.4|9=58|35=A|34=1|49=CLIENT|52=20260423-16:42:12.000|56=SERVER|98=0|108=30|10=111|"
    Then the engine should process it successfully

  Scenario: Processing a Heartbeat message (35=0)
    Given the FIX engine is initialized
    When it receives the raw FIX message "8=FIX.4.4|9=52|35=0|34=2|49=CLIENT|52=20260423-16:42:42.000|56=SERVER|10=111|"
    Then the engine should process it successfully

  Scenario: Processing a New Order Single - Buy Limit (35=D)
    Given the FIX engine is initialized
    When it receives the raw FIX message "8=FIX.4.4|9=112|35=D|34=3|49=CLIENT|52=20260423-16:43:00.000|56=SERVER|11=ORD001|21=1|38=100|40=2|44=150.50|54=1|55=AAPL|59=0|60=20260423-16:43:00.000|10=111|"
    Then the engine should publish an OrderReceived event
    And the event should contain an order for "AAPL" with quantity 100

  Scenario: Processing a New Order Single - Sell Market (35=D)
    Given the FIX engine is initialized
    When it receives the raw FIX message "8=FIX.4.4|9=104|35=D|34=4|49=CLIENT|52=20260423-16:43:05.000|56=SERVER|11=ORD002|21=1|38=500|40=1|54=2|55=MSFT|59=0|60=20260423-16:43:05.000|10=111|"
    Then the engine should publish an OrderReceived event
    And the event should contain an order for "MSFT" with quantity 500

  Scenario: Processing an Execution Report - New / ACK (35=8)
    Given the FIX engine is initialized
    When it receives the raw FIX message "8=FIX.4.4|9=113|35=8|34=1|49=SERVER|52=20260423-16:43:00.100|56=CLIENT|6=0|11=ORD001|14=0|17=EXEC001|37=SYS001|39=0|54=1|55=AAPL|150=0|151=100|10=111|"
    Then the engine should process it successfully

  Scenario: Processing an Execution Report - Full Fill (35=8)
    Given the FIX engine is initialized
    When it receives the raw FIX message "8=FIX.4.4|9=120|35=8|34=4|49=SERVER|52=20260423-16:43:06.000|56=CLIENT|6=0|11=ORD002|14=0|17=EXEC003|37=NONE|39=8|54=2|55=MSFT|58=Short Locates Unavailable|150=8|151=0|10=111|"
    Then the engine should process it successfully

  Scenario: Processing a Logout message (35=5)
    Given the FIX engine is initialized
    When it receives the raw FIX message "8=FIX.4.4|9=52|35=5|34=6|49=CLIENT|52=20260423-16:44:00.000|56=SERVER|10=111|"
    Then the engine should process it successfully
