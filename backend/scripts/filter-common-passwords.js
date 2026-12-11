// Regenerates src/main/resources/security/common-passwords.txt (RN12) from a SecLists password list.
//
// 1. Download the list (about 8 MB, MIT license):
//    curl -sSfL -o xato-1000000.txt https://raw.githubusercontent.com/danielmiessler/SecLists/master/Passwords/Common-Credentials/xato-net-10-million-passwords-1000000.txt
// 2. From the backend folder:
//    node scripts/filter-common-passwords.js xato-1000000.txt src/main/resources/security/common-passwords.txt
//
// Keeps only passwords with 15 to 64 characters: shorter ones already fail the length rule (RN04).

const fs = require('fs');

const [source, target] = process.argv.slice(2);
if (!source || !target) {
	console.error('Usage: node filter-common-passwords.js <source-list> <target-file>');
	process.exit(1);
}

const seen = new Set();
const kept = [];
for (const line of fs.readFileSync(source, 'utf8').split(/\r?\n/)) {
	// Same normalization as PasswordPolicy: NFC, and length counted in Unicode characters
	const password = line.normalize('NFC');
	const length = [...password].length;
	if (length < 15 || length > 64) {
		continue;
	}
	const key = password.toLowerCase();
	if (!seen.has(key)) {
		seen.add(key);
		kept.push(key);
	}
}

const header = [
	'# Common passwords refused at registration (RN12). One per line, compared case-insensitively.',
	'# Source: SecLists (MIT), Passwords/Common-Credentials/xato-net-10-million-passwords-1000000.txt',
	'# Filter: only passwords with 15 to 64 characters (shorter ones already fail RN04), lowercased, without duplicates',
	'# Regenerate with the script in backend/scripts/filter-common-passwords.js',
];
fs.writeFileSync(target, header.join('\n') + '\n' + kept.join('\n') + '\n');
console.log(`${kept.length} passwords written to ${target}`);
