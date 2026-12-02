.PHONY: build run

build:
	mkdir -p build/classes
	javac --release 8 -cp lib/EasyModbusJava.jar -d build/classes src/*.java

run: build
	java -cp build/classes:lib/EasyModbusJava.jar main $(RUN_ARGS)

ifeq ($(firstword $(MAKECMDGOALS)),run)
RUN_ARGS := $(wordlist 2,$(words $(MAKECMDGOALS)),$(MAKECMDGOALS))

# Treat extra words after "run" as arguments instead of build targets.
%:
	@:
endif
