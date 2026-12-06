# A short tour: inheritance, blocks, recursion, hashes and a rescued error.
class Animal
  def initialize(name)
    @name = name
  end
  def speak
    @name + " makes a sound"
  end
end

class Dog < Animal
  def speak
    @name + " says woof"
  end
end

def twice
  yield
  yield
end

def fib(n)
  if n < 2
    n
  else
    fib(n - 1) + fib(n - 2)
  end
end

puts Dog.new("Rex").speak
puts Animal.new("Generic").speak
twice { puts "hello from a block" }
puts fib(20)

h = { :a => 1, "b" => 2 }
puts h[:a] + h["b"]

begin
  raise "something went wrong"
rescue => e
  puts "rescued: " + e.to_s
end
