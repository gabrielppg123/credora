package br.com.credora.bdd;
import org.junit.platform.suite.api.*;
@Suite @IncludeEngines("cucumber") @SelectClasspathResource("features") @ConfigurationParameter(key="cucumber.glue",value="br.com.credora.bdd")
public class CucumberTest {}
