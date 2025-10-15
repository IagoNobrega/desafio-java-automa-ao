package com.everis.util;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

import org.apache.commons.lang3.reflect.FieldUtils;
import org.apache.commons.lang3.reflect.MethodUtils;
import org.junit.rules.TestWatcher;
import org.junit.runner.Description;
import org.openqa.selenium.UnexpectedAlertBehaviour;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.remote.CapabilityType;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.reporter.ExtentSparkReporter; // <-- usa SparkReporter
import com.everis.pages.BasePage;

import io.cucumber.core.backend.TestCaseState;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import io.github.bonigarcia.wdm.WebDriverManager;

public class Hooks extends TestWatcher {

	private static WebDriver driver;
	private static ExtentReports extentReport;
	private static Scenario scenario;
	private static ExtentTest extentTest;

	public Hooks() {
		super();
	}

	@Override
	protected void starting(Description description) {
		super.starting(description);
		new File("target/report").mkdirs();
		new File("target/report/html").mkdirs();
		new File("target/report/html/img").mkdirs();

		// nome do arquivo de relatório baseado na descrição do teste (limpa caracteres inválidos)
		String safeName = description.getDisplayName().replaceAll("[^a-zA-Z0-9\\-_.]", "_");
		String reportPath = "target/report/html/" + safeName + ".html";

		ExtentSparkReporter sparkReporter = new ExtentSparkReporter(reportPath);
		// Configurações do relatório (opcionais)
		try {
			sparkReporter.config().setDocumentTitle("Relatório de Testes");
		} catch (Exception e) {
			// Alguns métodos de configuração podem variar entre versões; ignorar se não suportado
		}

		extentReport = new ExtentReports();
		extentReport.attachReporter(sparkReporter);
		extentReport.setSystemInfo("os.name", System.getProperty("os.name"));
	}

	@Before
	public void beforeCenario(Scenario scenario) {
		Hooks.scenario = scenario;
		extentTest = extentReport.createTest("Cenario: " + scenario.getName(), scenario.getName());

		// Atribui tags como categorias
		Collection<String> tags = scenario.getSourceTagNames();
		for (String tag : tags) {
			extentTest.assignCategory(tag);
		}

		System.out.println("Cenario: " + scenario.getName());
	}

	@After
	public void afterCenario() throws IOException{
		if (scenario != null && scenario.isFailed()) {
			if (driver != null) {
				BasePage basePage = new BasePage();
				basePage.logPrintFail("The test is failed");

				Throwable throwable = logError(scenario);
				if (throwable != null) {
					extentTest.fail(throwable);
				}
			}
		}

		if (extentReport != null) {
			extentReport.flush();
		}

		if (driver != null) {
			try {
				driver.quit();
			} catch (Exception e) {
				// ignora exceções ao fechar driver
			} finally {
				driver = null;
			}
		}
	}

	private Throwable logError(Scenario scenario) {
		try {
			Field field = FieldUtils.getField(Scenario.class, "delegate", true);
			final TestCaseState testCase = (TestCaseState) field.get(scenario);

			Method getError = MethodUtils.getMatchingMethod(testCase.getClass(), "getError");
			if (getError != null) {
				getError.setAccessible(true);
				return (Throwable) getError.invoke(testCase);
			}
		} catch (Exception e) {
			System.err.println("error receiving exception: " + e);
		}
		return null;
	}

	@Override
	protected void finished(Description description) {
		super.finished(description);
	}

	public static WebDriver getDriver() {
		return driver;
	}

	public static ExtentTest getExtentTest() {
		return extentTest;
	}

	public static Scenario getScenario() {
		return scenario;
	}

	public static ExtentReports getExtentReports(){
		return extentReport;
	}

	public static void navigateToULRChrome(String url){
		String downloadFilepath = System.getProperty("user.dir") + "/target/temp";

		HashMap<String, Object> chromePrefs = new HashMap<String, Object>();
		chromePrefs.put("download.default_directory", downloadFilepath);
		chromePrefs.put("credentials_enable_service", false);

		ChromeOptions options = new ChromeOptions();
		options.setExperimentalOption("prefs", chromePrefs);
		options.addArguments("disable-infobars");
		options.setCapability(CapabilityType.UNEXPECTED_ALERT_BEHAVIOUR, UnexpectedAlertBehaviour.ACCEPT);

		WebDriverManager.chromedriver().setup();

		driver = new ChromeDriver(options);
		driver.manage().window().maximize();
		driver.navigate().to(url);
	}


	public static void navigateToULRChromeMobile(String url){
		String downloadFilepath = System.getProperty("user.dir") + "/target/temp";
		HashMap<String, Object> chromePrefs = new HashMap<String, Object>();
		chromePrefs.put("download.default_directory", downloadFilepath);
		chromePrefs.put("credentials_enable_service", false);

		ChromeOptions options = new ChromeOptions();
		options.setExperimentalOption("prefs", chromePrefs);
		options.addArguments("disable-infobars");
		options.addArguments("--disable-print-preview");

		Map<String, String> mobileEmulation = new HashMap<String, String>();
		mobileEmulation.put("deviceName", "iPhone X");
		options.setExperimentalOption("mobileEmulation", mobileEmulation);

		WebDriverManager.chromedriver().setup();

		driver = new ChromeDriver(options);
		driver.manage().window().maximize();
		driver.navigate().to(url);
	}
}
