from pathlib import Path
from reportlab.lib import colors
from reportlab.lib.enums import TA_CENTER, TA_JUSTIFY
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import ParagraphStyle, getSampleStyleSheet
from reportlab.lib.units import cm
from reportlab.platypus import (
    SimpleDocTemplate,
    Paragraph,
    Spacer,
    Table,
    TableStyle,
    PageBreak,
    ListFlowable,
    ListItem,
)


ROOT = Path(__file__).resolve().parent
OUT_DIR = ROOT / "see_pack"
OUT_DIR.mkdir(parents=True, exist_ok=True)

APP_NAME = "Smart Calorie Tracker"
TEAM = [
    "Jefin Joseph J",
    "Adharsh Pritham D",
    "Khushi Yoganand",
    "Rukmini K",
]
GUIDES = [
    "Mr. Pradeep Koratere",
    "Mr. Shankar M",
]
PAGES = [
    "WelcomeActivity",
    "MainActivity",
    "RegisterActivity",
    "HomeActivity",
    "AddFoodActivity",
    "LabelScanActivity",
    "FoodScanActivity",
    "HistoryActivity",
    "ReportActivity",
    "SettingsActivity",
    "AboutActivity",
]

STACK = [
    "Java and Android SDK",
    "SharedPreferences for local cache, theme mode, and offline continuity",
    "Firebase Authentication with Email/Password",
    "Cloud Firestore for user profile and food log storage",
    "USDA FoodData Central API for manual-entry nutrition lookup",
    "Hugging Face model integration for simple single-food scan flow",
    "ML Kit Text Recognition for nutrition label OCR",
    "RecyclerView and custom adapter for food-log history",
    "Android PdfDocument and FileProvider for report generation and open/share flow",
]

FEATURES = [
    "Login, signup, welcome screen, home dashboard, and 10+ activity flow",
    "Manual food entry with quantity-based calorie and macro calculation",
    "Label scan for packaged-food nutrition label detection using OCR",
    "Food scan for simple single-food image detection with manual fallback",
    "Daily calorie goal, protein target from gender and weight, and dashboard summary",
    "History page with RecyclerView and adapter-backed grouped meal logs",
    "Statistics page with charts, weekly summary, and structured PDF export",
    "Theme switching, reset logs, profile updates, and team/about section",
]


def build_styles():
    sample = getSampleStyleSheet()
    return {
        "title": ParagraphStyle(
            "Title",
            parent=sample["Title"],
            fontName="Helvetica-Bold",
            fontSize=22,
            leading=28,
            alignment=TA_CENTER,
            textColor=colors.HexColor("#0C6169"),
            spaceAfter=16,
        ),
        "subtitle": ParagraphStyle(
            "Subtitle",
            parent=sample["Normal"],
            fontName="Helvetica",
            fontSize=11,
            leading=15,
            alignment=TA_CENTER,
            textColor=colors.HexColor("#4C5B56"),
            spaceAfter=12,
        ),
        "heading": ParagraphStyle(
            "Heading",
            parent=sample["Heading2"],
            fontName="Helvetica-Bold",
            fontSize=14,
            leading=18,
            textColor=colors.HexColor("#0C6169"),
            spaceBefore=10,
            spaceAfter=6,
        ),
        "body": ParagraphStyle(
            "Body",
            parent=sample["BodyText"],
            fontName="Helvetica",
            fontSize=10.5,
            leading=15,
            textColor=colors.HexColor("#1F2A24"),
            alignment=TA_JUSTIFY,
            spaceAfter=6,
        ),
        "bullet": ParagraphStyle(
            "Bullet",
            parent=sample["BodyText"],
            fontName="Helvetica",
            fontSize=10.5,
            leading=15,
            leftIndent=14,
            firstLineIndent=0,
            textColor=colors.HexColor("#1F2A24"),
        ),
        "small": ParagraphStyle(
            "Small",
            parent=sample["BodyText"],
            fontName="Helvetica",
            fontSize=9,
            leading=13,
            textColor=colors.HexColor("#4C5B56"),
        ),
        "cover_label": ParagraphStyle(
            "CoverLabel",
            parent=sample["Normal"],
            fontName="Helvetica-Bold",
            fontSize=11,
            leading=14,
            textColor=colors.HexColor("#1F2A24"),
        ),
    }


STYLES = build_styles()


def on_page(canvas, doc):
    canvas.saveState()
    canvas.setStrokeColor(colors.HexColor("#DCE5EF"))
    canvas.setLineWidth(0.7)
    canvas.line(doc.leftMargin, 1.4 * cm, A4[0] - doc.rightMargin, 1.4 * cm)
    canvas.setFont("Helvetica", 8.5)
    canvas.setFillColor(colors.HexColor("#4C5B56"))
    canvas.drawString(doc.leftMargin, 1.0 * cm, APP_NAME)
    canvas.drawRightString(A4[0] - doc.rightMargin, 1.0 * cm, f"Page {doc.page}")
    canvas.restoreState()


def paragraph(text, style="body"):
    return Paragraph(text, STYLES[style])


def bullet_list(items):
    return ListFlowable(
        [ListItem(paragraph(item, "bullet")) for item in items],
        bulletType="bullet",
        leftIndent=12,
    )


def info_table(rows, col_widths):
    table = Table(rows, colWidths=col_widths, hAlign="LEFT")
    table.setStyle(
        TableStyle(
            [
                ("BACKGROUND", (0, 0), (-1, 0), colors.HexColor("#DDF6F4")),
                ("TEXTCOLOR", (0, 0), (-1, 0), colors.HexColor("#0C6169")),
                ("FONTNAME", (0, 0), (-1, 0), "Helvetica-Bold"),
                ("FONTNAME", (0, 1), (-1, -1), "Helvetica"),
                ("FONTSIZE", (0, 0), (-1, -1), 9.5),
                ("LEADING", (0, 0), (-1, -1), 13),
                ("ROWBACKGROUNDS", (0, 1), (-1, -1), [colors.white, colors.HexColor("#F8FBFF")]),
                ("GRID", (0, 0), (-1, -1), 0.5, colors.HexColor("#C9DCF7")),
                ("VALIGN", (0, 0), (-1, -1), "MIDDLE"),
                ("LEFTPADDING", (0, 0), (-1, -1), 8),
                ("RIGHTPADDING", (0, 0), (-1, -1), 8),
                ("TOPPADDING", (0, 0), (-1, -1), 6),
                ("BOTTOMPADDING", (0, 0), (-1, -1), 6),
            ]
        )
    )
    return table


def section_title(text):
    return [Spacer(1, 0.15 * cm), paragraph(text, "heading")]


def build_cover(story, title, subtitle):
    story.extend(
        [
            Spacer(1, 1.6 * cm),
            paragraph(title, "title"),
            paragraph(subtitle, "subtitle"),
            Spacer(1, 0.6 * cm),
            info_table(
                [
                    ["Field", "Value"],
                    ["Project Type", "Android mini project / SEE submission"],
                    ["Department / College", "Update with your college format details"],
                    ["Academic Year", "Update as per submission year"],
                    ["Team", ", ".join(TEAM)],
                    ["Faculty Guides", ", ".join(GUIDES)],
                ],
                [5 * cm, 10 * cm],
            ),
            Spacer(1, 0.5 * cm),
            paragraph(
                "Formatting note: this draft pack is structured to be submission-ready, but you should still add your institution name, register numbers, class/section, and any certificate or signature pages required by your college template.",
                "small",
            ),
            PageBreak(),
        ]
    )


def build_main_report():
    path = OUT_DIR / "00_Project_Report_Smart_Calorie_Tracker.pdf"
    doc = SimpleDocTemplate(
        str(path),
        pagesize=A4,
        leftMargin=2.0 * cm,
        rightMargin=2.0 * cm,
        topMargin=1.8 * cm,
        bottomMargin=1.9 * cm,
        title=APP_NAME,
        author=", ".join(TEAM),
    )
    story = []
    build_cover(
        story,
        "Project Report",
        f"{APP_NAME} - SEE submission draft",
    )
    story.extend(section_title("1. Abstract"))
    story.append(
        paragraph(
            "Smart Calorie Tracker is an Android application designed to help users record meals, monitor calories and macronutrients, review daily and weekly trends, and generate a structured PDF report. The system combines manual food entry, OCR-based label scanning, simple food-image detection, Firebase-based authentication and cloud data storage, and RecyclerView-driven history presentation. The project targets both usability and SEE requirement coverage by including SharedPreferences, API integration, RecyclerView with adapter, Firebase Authentication, Firestore Database, and a pre-trained model based creative feature."
        )
    )

    story.extend(section_title("2. Objectives"))
    story.append(
        bullet_list(
            [
                "Provide a clean Android interface for calorie and macro tracking.",
                "Allow users to create an account, log in, and access their data across devices through Firebase.",
                "Support multiple food-input methods: manual entry, label scan, and food scan.",
                "Summarize user intake through dashboard, history, statistics, and PDF reporting.",
                "Demonstrate Android concepts required for SEE using a practical health-focused project.",
            ]
        )
    )

    story.extend(section_title("3. Screen Flow and Modules"))
    story.append(paragraph("The application currently includes the following main screens/modules:"))
    story.append(bullet_list(PAGES))

    story.extend(section_title("4. Technology Stack"))
    story.append(bullet_list(STACK))

    story.extend(section_title("5. Requirement Satisfaction Summary"))
    story.append(
        info_table(
            [
                ["Requirement", "Status", "Implementation summary"],
                ["Login, signup, home and 10-12 pages", "Completed", "11 activity flow with welcome, login, register, dashboard, add food, scans, history, statistics, settings, and about pages."],
                ["SharedPreferences", "Completed", "Used for theme mode, local cache, and app continuity."],
                ["API integration", "Completed", "USDA API for nutrition lookup and Hugging Face integration for food scan."],
                ["RecyclerView", "Completed", "History page uses RecyclerView for grouped meal logs."],
                ["Adapter", "Completed", "Custom FoodLogAdapter binds saved meal data to rows."],
                ["Firebase Authentication", "Completed", "Email/Password auth wired in Register, Login, and session flow."],
                ["Firebase Database", "Completed", "Cloud Firestore stores user profile and food logs."],
                ["Creative/core idea", "Completed", "Label scan with OCR plus food scan with pretrained model fallback flow."],
                ["GitHub collaboration proof", "Pending final demonstration", "Team should still capture commit, push, and pull proof in Android Studio before final submission."],
            ],
            [4.2 * cm, 2.4 * cm, 8.4 * cm],
        )
    )

    story.extend(section_title("6. Core Functional Modules"))
    module_rows = [
        ["Module", "Description"],
        ["Authentication", "Firebase Email/Password signup, login, session restore, and logout."],
        ["Profile and goals", "Gender, weight, calorie goal, and computed protein target."],
        ["Manual entry", "Food name plus quantity, USDA lookup with local nutrition fallback."],
        ["Label scan", "ML Kit OCR extracts food label text and nutrition values."],
        ["Food scan", "Single-food image detection through pretrained model integration with manual fallback."],
        ["History", "RecyclerView-based day-wise list of meals and macro details."],
        ["Statistics and PDF", "Daily summary, weekly trend, macro overview, structured PDF generation and open/share flow."],
    ]
    story.append(info_table(module_rows, [4 * cm, 10.8 * cm]))

    story.extend(section_title("7. System Workflow"))
    story.append(
        bullet_list(
            [
                "User opens the app and reaches the welcome, login, or registration flow.",
                "Firebase Authentication validates signup and login requests.",
                "User profile data is stored in Firestore and cached locally for smooth UI access.",
                "Food can be added manually, scanned from a label, or detected from a simple food image.",
                "Nutrition values are calculated from API data or local repository fallback.",
                "Each saved meal log is written to Firestore and refreshed into the local cache.",
                "Home, History, and Statistics screens read the synchronized food-log data and generate insights.",
            ]
        )
    )

    story.extend(section_title("8. Firebase Integration Summary"))
    story.append(
        paragraph(
            "Firebase Authentication is enabled through Email/Password sign-in. Cloud Firestore stores user profile data under <b>users/{uid}</b> and food logs under <b>users/{uid}/foodLogs</b>. SharedPreferences remains in the app as a local cache and theme store so the interface stays responsive even while cloud data is being refreshed."
        )
    )
    story.append(
        info_table(
            [
                ["Area", "Key files"],
                ["Firebase auth/session", "MainActivity.java, RegisterActivity.java, WelcomeActivity.java, FirebaseSyncManager.java"],
                ["Firestore profile sync", "SettingsActivity.java, FirebaseSyncManager.java, UserAccount.java"],
                ["Firestore food log sync", "AddFoodActivity.java, LabelScanActivity.java, FoodScanActivity.java, HistoryActivity.java, ReportActivity.java"],
            ],
            [4.4 * cm, 10.2 * cm],
        )
    )

    story.extend(section_title("9. Firestore Data Model"))
    story.append(
        info_table(
            [
                ["Collection / Path", "Purpose", "Key fields"],
                ["users/{uid}", "Stores the signed-in user's profile", "name, age, dob, nationality, gender, weightKg, username, email, calorieGoal"],
                ["users/{uid}/foodLogs/{logId}", "Stores each meal log", "foodName, quantity, calories, protein, carbs, fats, timestamp"],
            ],
            [4.1 * cm, 4.1 * cm, 6.6 * cm],
        )
    )

    story.extend(section_title("10. API and Scanning Summary"))
    story.append(
        bullet_list(
            [
                "USDA FoodData Central API provides nutrition values for manual food entry.",
                "ML Kit Text Recognition reads nutrition labels from uploaded or captured packet images.",
                "Hugging Face model integration supports simple single-food image detection for demo use.",
                "If food scan detection is unclear, the app asks the user to enter the food name manually so nutrition can still be calculated.",
            ]
        )
    )

    story.extend(section_title("11. RecyclerView and Adapter Summary"))
    story.append(
        paragraph(
            "The History screen demonstrates dynamic list rendering using RecyclerView and a custom adapter. The adapter binds each FoodLog object to a reusable item row and supports grouped display for today and yesterday. This satisfies the SEE requirement while also making the activity scalable for growing log history."
        )
    )

    story.extend(section_title("12. Important File Mapping"))
    story.append(
        info_table(
            [
                ["Area", "Primary files"],
                ["Authentication", "RegisterActivity.java, MainActivity.java, WelcomeActivity.java, FirebaseSyncManager.java"],
                ["Local cache / theme", "AppPreferences.java, ThemeHelper.java"],
                ["Manual nutrition", "AddFoodActivity.java, UsdaNutritionService.java, NutritionRepository.java"],
                ["Label scan", "LabelScanActivity.java, ScanImageHelper.java"],
                ["Food scan", "FoodScanActivity.java, HuggingFaceFoodScanService.java, ScanImageHelper.java"],
                ["History and adapter", "HistoryActivity.java, FoodLogAdapter.java, FoodLog.java"],
                ["Statistics and PDF", "ReportActivity.java, NutritionRingView.java"],
                ["Settings and profile", "SettingsActivity.java, UserAccount.java"],
            ],
            [4.3 * cm, 10.3 * cm],
        )
    )

    story.extend(section_title("13. Testing and Current Status"))
    story.append(
        bullet_list(
            [
                "Gradle build verification completed successfully (`assembleDebug`).",
                "Android lint verification completed successfully (`lintDebug`).",
                "Firebase Console setup completed for Authentication and Cloud Firestore.",
                "Label scan OCR parser improved for real nutrition-label rows.",
                "Food scan is best demonstrated with simple single-food images such as banana, pizza, burger, and dosa.",
                "GitHub commit/push/pull evidence should still be captured before final SEE submission.",
            ]
        )
    )

    story.extend(section_title("14. Suggested Demonstration Sequence"))
    story.append(
        bullet_list(
            [
                "Register a new Firebase account.",
                "Log in and open the dashboard.",
                "Set calorie goal and profile metrics in Settings.",
                "Add one meal through Manual Entry.",
                "Scan one packet image through Label Scan.",
                "Upload one simple single-food image through Food Scan.",
                "Show History RecyclerView, Statistics page, and generated PDF report.",
                "Open Firestore in Firebase Console to show cloud-stored food logs.",
            ]
        )
    )

    story.extend(section_title("15. Conclusion and Future Scope"))
    story.append(
        paragraph(
            "The Smart Calorie Tracker project satisfies the major coding requirements of the SEE rubric and presents them through a meaningful health application. It combines a polished multi-screen Android UI with Firebase-based authentication and storage, API integration, RecyclerView usage, OCR-based label scan, and pretrained-model assisted food scan. Future scope can include more accurate meal-image detection for mixed dishes, richer cloud analytics, and stronger GitHub workflow evidence in the final report set."
        )
    )

    doc.build(story, onFirstPage=on_page, onLaterPages=on_page)
    return path


def build_topic_pdf(filename, title, subtitle, sections):
    path = OUT_DIR / filename
    doc = SimpleDocTemplate(
        str(path),
        pagesize=A4,
        leftMargin=2.0 * cm,
        rightMargin=2.0 * cm,
        topMargin=1.8 * cm,
        bottomMargin=1.9 * cm,
        title=title,
        author=", ".join(TEAM),
    )
    story = [
        Spacer(1, 0.4 * cm),
        paragraph(title, "title"),
        paragraph(subtitle, "subtitle"),
    ]
    for section_name, content in sections:
        story.extend(section_title(section_name))
        if isinstance(content, list):
            story.append(bullet_list(content))
        else:
            story.append(paragraph(content))
    doc.build(story, onFirstPage=on_page, onLaterPages=on_page)
    return path


def build_viva_pack():
    files = []
    files.append(
        build_topic_pdf(
            "4.1_Project_Overview.pdf",
            "4.1 Project Overview",
            f"{APP_NAME} - viva quick reference",
            [
                ("Project idea", "Smart Calorie Tracker is an Android mini project for calorie, macro, and meal tracking. It supports manual entry, label scan, food scan, dashboard analytics, history, settings, and PDF reporting."),
                ("Main screens", PAGES),
                ("What makes it useful", [
                    "Multiple food input methods",
                    "Daily calorie and protein goal awareness",
                    "Cross-device login and data sync through Firebase",
                    "Structured statistics report generation",
                ]),
                ("One-line viva answer", "This project helps users track calories and macros through manual entry, packet-label OCR, and simple food-image detection while demonstrating Android UI, storage, APIs, RecyclerView, adapter usage, and Firebase integration."),
            ],
        )
    )
    files.append(
        build_topic_pdf(
            "4.2_SharedPreferences.pdf",
            "4.2 SharedPreferences Implementation",
            "Where local storage is still used in the project",
            [
                ("Concept", "SharedPreferences is used for lightweight key-value storage on the device. In this project, it is retained as a local cache and continuity layer even after Firebase integration."),
                ("Where it is used", [
                    "Theme mode (light/dark) storage",
                    "Current user cache for quick UI restore",
                    "Local cached food logs after Firestore sync",
                    "App continuity when screens reopen",
                ]),
                ("Key file", "AppPreferences.java is the main helper class handling preference reads/writes."),
                ("Why it matters", "This shows that the app supports both local app-state persistence and cloud-backed data flow, which is stronger than using only one storage style."),
            ],
        )
    )
    files.append(
        build_topic_pdf(
            "4.3_API_Integration.pdf",
            "4.3 API Integration and Scan Flow",
            "USDA, OCR, and pretrained model usage",
            [
                ("Manual entry API", [
                    "USDA FoodData Central API is used to fetch nutrition values for food name + quantity input.",
                    "If USDA does not return a match, the app falls back to its local nutrition repository.",
                ]),
                ("Label scan", [
                    "ML Kit Text Recognition reads the nutrition label.",
                    "The parser extracts calories, protein, carbohydrates, and fats from OCR text.",
                ]),
                ("Food scan", [
                    "Hugging Face integration is used for simple single-food image detection.",
                    "If detection is unclear, the app asks the user to enter the food name manually and then continues with nutrition lookup.",
                ]),
                ("Files to mention", [
                    "UsdaNutritionService.java",
                    "LabelScanActivity.java",
                    "HuggingFaceFoodScanService.java",
                    "FoodScanActivity.java",
                ]),
            ],
        )
    )
    files.append(
        build_topic_pdf(
            "4.4_RecyclerView_and_Adapter.pdf",
            "4.4 RecyclerView and Adapter",
            "History-page implementation summary",
            [
                ("Why RecyclerView is used", "The History page displays a dynamic list of saved meal logs, so RecyclerView is the correct Android component for scalable list rendering."),
                ("How it works", [
                    "HistoryActivity prepares today and yesterday meal lists.",
                    "FoodLogAdapter binds each FoodLog object to the item layout.",
                    "The same adapter pattern supports efficient reuse of rows when the list grows.",
                ]),
                ("Files to mention", [
                    "HistoryActivity.java",
                    "FoodLogAdapter.java",
                    "item_food_log.xml",
                    "activity_history.xml",
                ]),
                ("Short viva line", "RecyclerView is used in the History page because the number of food logs changes dynamically, and a custom adapter binds each meal entry to the row layout."),
            ],
        )
    )
    files.append(
        build_topic_pdf(
            "4.5_Firebase_Authentication_and_Firestore.pdf",
            "4.5 Firebase Authentication and Firestore",
            "Cloud auth and database integration summary",
            [
                ("Authentication", [
                    "Firebase Email/Password Authentication is enabled in Firebase Console.",
                    "RegisterActivity creates a Firebase account.",
                    "MainActivity signs the user in.",
                    "WelcomeActivity restores session if the user is already authenticated.",
                ]),
                ("Database", [
                    "Cloud Firestore stores user profile data under users/{uid}.",
                    "Food logs are stored under users/{uid}/foodLogs.",
                    "Settings updates calorie goal, gender, and weight through Firestore.",
                    "Home, History, and Report refresh cached values from Firestore.",
                ]),
                ("Files to mention", [
                    "FirebaseSyncManager.java",
                    "RegisterActivity.java",
                    "MainActivity.java",
                    "SettingsActivity.java",
                    "AddFoodActivity.java",
                    "HistoryActivity.java",
                ]),
                ("Why this satisfies SEE", "The project now demonstrates both Firebase Authentication and Firebase Database usage in real Android code, not just console setup."),
            ],
        )
    )
    files.append(
        build_topic_pdf(
            "4.6_Creative_Idea_and_Viva_Modification_Notes.pdf",
            "4.6 Creative Idea and Viva Modification Notes",
            "How to explain the project’s core idea and handle jury changes",
            [
                ("Creative/core idea", "The project combines nutrition tracking with AI-assisted scanning. Label scan extracts nutrition from a packet image, while food scan detects simple food images and falls back to manual name entry if detection is unclear."),
                ("What to say in viva", [
                    "Food scan is intended mainly for simple single-food images such as banana, pizza, burger, or dosa.",
                    "Label scan is intended for packaged-food nutrition labels.",
                    "Manual entry remains the stable fallback for unsupported or unclear food items.",
                ]),
                ("Likely modification questions", [
                    "Change calorie goal or protein formula",
                    "Add a new supported food to the nutrition repository",
                    "Explain where Firebase saves logs",
                    "Explain how RecyclerView and adapter are connected",
                    "Explain why OCR and food scan are separate features",
                ]),
                ("Prepared answer style", "Respond by showing the relevant activity/service/helper file and explaining the flow from user input -> processing -> save -> UI update."),
            ],
        )
    )
    return files


def build_index():
    path = OUT_DIR / "README_SEE_Pack.txt"
    text = """Smart Calorie Tracker SEE Document Pack

Files included:
00_Project_Report_Smart_Calorie_Tracker.pdf
4.1_Project_Overview.pdf
4.2_SharedPreferences.pdf
4.3_API_Integration.pdf
4.4_RecyclerView_and_Adapter.pdf
4.5_Firebase_Authentication_and_Firestore.pdf
4.6_Creative_Idea_and_Viva_Modification_Notes.pdf

Notes:
- This pack assumes 4.1 to 4.6 are six viva/reference PDFs.
- Update college-specific placeholders such as institution name, department, academic year, and register numbers before final submission if required.
- Add GitHub repository URL / screenshots after final commit-push-pull demo is completed.
"""
    path.write_text(text, encoding="utf-8")
    return path


def main():
    created = [build_main_report()]
    created.extend(build_viva_pack())
    created.append(build_index())
    print("Created files:")
    for path in created:
        print(path)


if __name__ == "__main__":
    main()
