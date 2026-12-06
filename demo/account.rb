# A bank account: a class with state, a rescued error, then an uncaught one.
# The last line never runs; Go and Java both stop with exit code 1.
class Account
  def initialize(owner, balance)
    @owner = owner
    @balance = balance
  end

  def deposit(amount)
    @balance = @balance + amount
  end

  def withdraw(amount)
    if amount > @balance
      raise "not enough money"
    end
    @balance = @balance - amount
  end

  def balance
    @balance
  end
end

acc = Account.new("Leah", 100)
acc.deposit(50)
puts acc.balance
acc.withdraw(30)
puts acc.balance

begin
  acc.withdraw(500)
rescue => e
  puts "error: " + e.to_s
end
puts acc.balance

acc.withdraw(1000)
puts "this line is never reached"
